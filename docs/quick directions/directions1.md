# Things to add right now
1. Login/create account page:
    - click to show password
    - Also minimum password requirements
        - Just use the new nist guideline not the old one that requires a bunch of complex things. 
2. Allow profile editing, users should be able to edit their info. Regular users should only be able to change their name. We should also add profile pages that other users can access, eventually we are trying to store a database of users so its easier for everyone to connect. 
3. We need comments. Just regular comments are fine
4. Its time to create a user management dashboard for admins
    - Admins should be able to access a user management dashboard through the homepage. Maybe just a button inside the profile page that leads to the dashboard. 
    - The dashboard will have sidebars for every type of feature so its easier to manage
    - The dashboard should allow for adding new admins, blocking people (block will just block them from making new posts and comments), creating new flairs and assigning flairs to different forumboard categories (공지, 자유, etc since we'll be adding more). 
    - Blocking people should be done in a tab of the sidebar specifically for member management. Blocking and adding new admins should be possible through the same tab. Its just going to be general member management so it should have a list of all registered members, and an ellipsis to show all the options like blocking and stuff for individual members. We also need a way to quickly search people. Every option should probably just show a popup for detailed options like number of days to be blocked. There should also be a manage roles option so that you can add admins. Eventually if we end up having other roles it should also be done here. One more option in tje ellipsis menu: view profile should lead the admin straight to the profile page of a user. 
    - We also need a way to store deleted posts and comments before they are completely deleted (7 days before being permanently deleted). This way deleted posts can be undone if we have to. The dashboard should show all posts in one page in one of the sidebar tabs. 
5. Small frontend change. For the flair filer instead of saying flair it should say filter (필터). And inside the dropdown box the default selection should be All posts (전체글). 