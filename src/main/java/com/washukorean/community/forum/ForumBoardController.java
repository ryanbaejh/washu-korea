package com.washukorean.community.forum;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/boards")
public class ForumBoardController {
    private final ForumBoardRepository boards;

    public ForumBoardController(ForumBoardRepository boards) {
        this.boards = boards;
    }

    @GetMapping
    public List<ForumBoard.BoardSummary> listBoards() {
        return boards.findByStatusOrderByDisplayOrderAscIdAsc(ForumBoard.Status.ACTIVE)
                .stream().map(ForumBoard::toSummary).toList();
    }
}
