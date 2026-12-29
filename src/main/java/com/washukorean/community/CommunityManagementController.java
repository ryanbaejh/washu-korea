package com.washukorean.community;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api")
@Transactional
public class CommunityManagementController {
    private final JdbcTemplate db;
    private final com.washukorean.community.forum.UploadService uploads;
    public CommunityManagementController(JdbcTemplate db, com.washukorean.community.forum.UploadService uploads) { this.db=db; this.uploads=uploads; }
    @ModelAttribute void noCache(HttpServletResponse r) { r.setHeader("Cache-Control","no-store"); }
    record Actor(long id, String role, boolean blocked) { boolean admin() { return !role.equals("MEMBER"); } }
    private Actor actor(Principal p) {
        if(p==null) throw error(401,"Sign in required");
        return db.query("SELECT id,role,coalesce(blocked_until>CURRENT_TIMESTAMP,false) FROM users WHERE email=? AND account_status='ACTIVE' FOR UPDATE",(r,n)->new Actor(r.getLong(1),r.getString(2),r.getBoolean(3)),p.getName()).stream().findFirst().orElseThrow(()->error(401,"Sign in required"));
    }
    private Actor admin(Principal p) { Actor a=actor(p); if(!a.admin()) throw error(403,"Administrator access required"); return a; }
    private static ResponseStatusException error(int status,String message) { return new ResponseStatusException(HttpStatus.valueOf(status),message); }
    private void audit(Actor a,String action,long id,String detail) { db.update("INSERT INTO admin_audit(actor_id,action,target_id,detail) VALUES(?,?,?,?)",a.id,action,id,detail); }
    private void page(int page) { if(page<0 || page>1000000) throw error(400,"Invalid page"); }
    private Map<String,Object> results(String from,String columns,String order,int page,Object...args) {
        page(page); long count=db.queryForObject("SELECT count(*) "+from,Long.class,args);
        var values=new ArrayList<>(Arrays.asList(args));values.add(25);values.add(page*25);
        return Map.of("items",db.queryForList("SELECT "+columns+" "+from+" ORDER BY "+order+" LIMIT ? OFFSET ?",values.toArray()),"total",count,"page",page);
    }
    @GetMapping("/management/me") public Map<String,Object> me(Principal p) { Actor a=actor(p); return Map.of("id",a.id,"role",a.role,"blocked",a.blocked); }
    record ProfileInput(@NotBlank @Size(max=60) String displayName,
                        com.washukorean.community.user.Affiliation affiliation,
                        @Size(max=120) String program,
                        @Min(1) @Max(12) Integer graduationMonth,
                        @Min(1000) @Max(9999) Integer graduationYear,
                        @Size(max=40) @Pattern(regexp="[0-9+(). xX-]*") String phoneNumber,
                        Boolean showEmail, Boolean showAffiliation, Boolean showProgram,
                        Boolean showGraduation, Boolean showPhone) {}
    @PutMapping("/users/me/profile") public Map<String,String> updateProfile(Principal p,@Valid @RequestBody ProfileInput input) {
        Actor a=actor(p);
        db.update("UPDATE public_profiles SET display_name=? WHERE user_id=?",input.displayName.strip(),a.id);
        // Preserve the legacy name-only update. The full editor always sends affiliation.
        if (input.affiliation != null) {
            if (input.graduationMonth != null && input.graduationYear == null) throw error(400,"Graduation month requires a year");
            db.update("UPDATE users SET affiliation=? WHERE id=?",input.affiliation.name(),a.id);
            db.update("""
                UPDATE public_profiles SET major_or_program=?,graduation_month=?,graduation_year=?,phone_number=?,
                    show_email=?,show_affiliation=?,show_program=?,show_graduation=?,show_phone=? WHERE user_id=?
                """, optionalText(input.program),input.graduationMonth,input.graduationYear,optionalText(input.phoneNumber),
                Boolean.TRUE.equals(input.showEmail),Boolean.TRUE.equals(input.showAffiliation),Boolean.TRUE.equals(input.showProgram),
                Boolean.TRUE.equals(input.showGraduation),Boolean.TRUE.equals(input.showPhone),a.id);
        }
        return Map.of("message","Profile saved.");
    }
    private static String optionalText(String value) { return value == null || value.isBlank() ? null : value.strip(); }
    @GetMapping("/users/{id}/profile") public Map<String,Object> profile(@PathVariable long id,Principal p) {
        actor(p);
        var row=db.queryForList("""
            SELECT p.user_id AS id,p.display_name,
                CASE WHEN p.show_email THEN u.email END AS email,
                CASE WHEN p.show_affiliation THEN u.affiliation END AS affiliation,
                CASE WHEN p.show_program THEN p.major_or_program END AS program,
                CASE WHEN p.show_graduation THEN p.graduation_month END AS graduation_month,
                CASE WHEN p.show_graduation THEN p.graduation_year END AS graduation_year,
                CASE WHEN p.show_phone THEN p.phone_number END AS phone_number
            FROM public_profiles p JOIN users u ON u.id=p.user_id WHERE p.user_id=? AND u.account_status='ACTIVE'
            """,id).stream().findFirst().orElseThrow(()->error(404,"Member not found"));
        row.values().removeIf(Objects::isNull);
        return row;
    }
    @GetMapping("/flairs") public List<Map<String,Object>> flairs() { return db.queryForList("SELECT f.code,f.name_en,f.name_ko,b.slug AS board,f.admin_only FROM forum_flairs f JOIN forum_boards b ON b.id=f.board_id WHERE b.status='ACTIVE' ORDER BY f.code"); }
    @GetMapping("/admin/members") public Map<String,Object> members(Principal p,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page) {
        admin(p);if(q.length()>100) throw error(400,"Search too long");
        String search="%"+q+"%"; return results("FROM users u LEFT JOIN public_profiles p ON p.user_id=u.id WHERE u.email ILIKE ? OR p.display_name ILIKE ?","u.id,u.email,u.role,u.blocked_until,u.block_reason,p.display_name","u.id",page,search,search);
    }
    record Block(@Min(0) @Max(3650) int days,@Size(max=500) String reason) {}
    @PutMapping("/admin/members/{id}/block") public Map<String,String> block(Principal p,@PathVariable long id,@Valid @RequestBody Block input) {
        Actor a=admin(p); var roles=db.queryForList("SELECT role FROM users WHERE id=? FOR UPDATE",String.class,id);
        if(roles.isEmpty()) throw error(404,"Member not found");
        if(id==a.id || roles.getFirst().equals("SUPER_ADMIN") || (!a.role.equals("SUPER_ADMIN") && !roles.getFirst().equals("MEMBER"))) throw error(403,"Cannot block this administrator");
        db.update("UPDATE users SET blocked_until=CASE WHEN ?=0 THEN NULL ELSE CURRENT_TIMESTAMP + (? * INTERVAL '1 day') END,block_reason=? WHERE id=?",input.days,input.days,input.reason,id);
        audit(a,"BLOCK",id,input.days+" days: "+input.reason);return Map.of("message","Restriction saved.");
    }
    record Role(@Pattern(regexp="MEMBER|ADMIN|SUPER_ADMIN") @NotNull String role) {}
    @PutMapping("/admin/members/{id}/role") public Map<String,String> role(Principal p,@PathVariable long id,@Valid @RequestBody Role input) {
        // Serialize role changes, including the last-super-admin check.
        db.execute("LOCK TABLE users IN SHARE ROW EXCLUSIVE MODE");Actor a=admin(p);
        var old=db.queryForList("SELECT role FROM users WHERE id=?",String.class,id);if(old.isEmpty()) throw error(404,"Member not found");
        if(!a.role.equals("SUPER_ADMIN") && (old.getFirst().equals("SUPER_ADMIN") || input.role.equals("SUPER_ADMIN") || id==a.id)) throw error(403,"Super administrator required");
        if(old.getFirst().equals("SUPER_ADMIN") && !input.role.equals("SUPER_ADMIN") && db.queryForObject("SELECT count(*) FROM users WHERE role='SUPER_ADMIN' AND account_status='ACTIVE'",Long.class)<=1) throw error(409,"Keep at least one super administrator");
        db.update("UPDATE users SET role=? WHERE id=?",input.role,id);audit(a,"ROLE",id,input.role);return Map.of("message","Role saved.");
    }
    record Flair(@NotBlank @Pattern(regexp="[A-Z][A-Z0-9_]{0,29}") String code,@NotBlank @Size(max=60) String nameEn,@NotBlank @Size(max=60) String nameKo,@NotBlank String board,boolean adminOnly) {}
    @PutMapping("/admin/flairs") public Map<String,String> flair(Principal p,@Valid @RequestBody Flair f) {
        Actor a=admin(p);var boards=db.queryForList("SELECT id FROM forum_boards WHERE slug=? AND status='ACTIVE'",Long.class,f.board);if(boards.isEmpty()) throw error(400,"Unknown board");
        db.update("INSERT INTO forum_flairs(code,name_en,name_ko,board_id,admin_only) VALUES(?,?,?,?,?) ON CONFLICT(code) DO UPDATE SET name_en=excluded.name_en,name_ko=excluded.name_ko,board_id=excluded.board_id,admin_only=excluded.admin_only",f.code,f.nameEn.strip(),f.nameKo.strip(),boards.getFirst(),f.adminOnly || f.board.equals("announcements"));
        db.update("UPDATE posts SET board_id=? WHERE flair=?",boards.getFirst(),f.code);audit(a,"FLAIR",boards.getFirst(),f.code);return Map.of("message","Flair saved.");
    }
    private void livePost(long id) { if(!Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM posts p JOIN forum_boards b ON b.id=p.board_id WHERE p.id=? AND p.status='PUBLISHED' AND b.status='ACTIVE')",Boolean.class,id))) throw error(404,"Post not found"); }
    record Comment(@NotBlank @Size(max=5000) String content) {}
    @GetMapping("/posts/{id}/comments") public Map<String,Object> comments(@PathVariable long id,@RequestParam(defaultValue="0") int page,Principal p) {
        livePost(id);return results("FROM comments c JOIN public_profiles p ON p.user_id=c.author_id WHERE c.post_id=? AND c.deleted_at IS NULL","c.id,c.author_id,p.display_name,c.content,c.created_at,c.updated_at","c.created_at,c.id",page,id);
    }
    @PostMapping("/posts/{id}/comments") public Map<String,Long> comment(@PathVariable long id,Principal p,@Valid @RequestBody Comment input) {
        Actor a=actor(p);if(a.blocked) throw error(403,"Posting is temporarily restricted");livePost(id);
        return Map.of("id",db.queryForObject("INSERT INTO comments(post_id,author_id,content) VALUES(?,?,?) RETURNING id",Long.class,id,a.id,input.content.strip()));
    }
    @PutMapping("/comments/{id}") public Map<String,String> editComment(@PathVariable long id,Principal p,@Valid @RequestBody Comment input) {
        Actor a=actor(p);if(a.blocked) throw error(403,"Posting is temporarily restricted");
        var rows=db.queryForList("SELECT post_id,author_id FROM comments WHERE id=? AND deleted_at IS NULL FOR UPDATE",id);if(rows.isEmpty()) throw error(404,"Comment not found");var c=rows.getFirst();livePost(((Number)c.get("post_id")).longValue());
        if(((Number)c.get("author_id")).longValue()!=a.id) throw error(403,"Only the author can edit");
        db.update("UPDATE comments SET content=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",input.content.strip(),id);return Map.of("message","Comment saved.");
    }
    @DeleteMapping("/comments/{id}") public Map<String,String> deleteComment(@PathVariable long id,Principal p) {
        Actor a=actor(p);int count=db.update("UPDATE comments SET deleted_at=CURRENT_TIMESTAMP,deleted_by=? WHERE id=? AND deleted_at IS NULL AND (author_id=? OR ?)",a.id,id,a.id,a.admin());if(count==0) throw error(404,"Comment unavailable");if(a.admin()) audit(a,"DELETE_COMMENT",id,"");return Map.of("message","Comment deleted.");
    }
    @GetMapping("/admin/content") public Map<String,Object> content(Principal p,@RequestParam(defaultValue="posts") String type,@RequestParam(defaultValue="false") boolean trash,@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page) {
        admin(p);if(q.length()>100) throw error(400,"Search too long");
        String table=type.equals("posts")?"posts":type.equals("comments")?"comments":null;if(table==null) throw error(400,"Unknown content type");
        String text=type.equals("posts")?"c.title":"c.content";
        return results("FROM "+table+" c LEFT JOIN public_profiles p ON p.user_id=c.author_id WHERE c.deleted_at IS "+(trash?"NOT NULL":"NULL")+" AND "+text+" ILIKE ?","c.*,p.display_name","c.id DESC",page,"%"+q+"%");
    }
    @PostMapping("/admin/restore/{type}/{id}") public Map<String,String> restore(Principal p,@PathVariable String type,@PathVariable long id) {
        Actor a=admin(p);String table=type.equals("posts")?"posts":type.equals("comments")?"comments":null;if(table==null) throw error(400,"Unknown content type");
        if(type.equals("comments")) {var posts=db.queryForList("SELECT post_id FROM comments WHERE id=?",Long.class,id);if(posts.isEmpty()) throw error(404,"Comment not found");livePost(posts.getFirst());}
        int count=db.update("UPDATE "+table+" SET deleted_at=NULL,deleted_by=NULL"+(type.equals("posts")?",status='PUBLISHED'":"")+" WHERE id=? AND deleted_at>CURRENT_TIMESTAMP-INTERVAL '7 days'",id);
        if(count==0) throw error(409,"Recovery period expired or item already restored");audit(a,"RESTORE_"+type,id,"");return Map.of("message","Restored.");
    }
    @Scheduled(initialDelay=60000,fixedDelay=60000)
    public void purge() {
        db.queryForList("SELECT id FROM posts WHERE deleted_at<=CURRENT_TIMESTAMP-INTERVAL '7 days' FOR UPDATE");
        // Detach uploads so the existing abandoned-upload worker removes the files.
        db.update("UPDATE post_uploads SET post_id=NULL,created_at=CURRENT_TIMESTAMP-INTERVAL '25 hours' WHERE post_id IN (SELECT id FROM posts WHERE deleted_at<=CURRENT_TIMESTAMP-INTERVAL '7 days')");
        db.update("DELETE FROM comments WHERE deleted_at<=CURRENT_TIMESTAMP-INTERVAL '7 days'");
        db.update("DELETE FROM posts WHERE deleted_at<=CURRENT_TIMESTAMP-INTERVAL '7 days'");
        uploads.cleanupAbandoned();
    }
}
