# Things to add right now
1. Login/create account page:
    - click to show password
    - Also minimum password requirements
        - Just use the new nist guideline not the old one that requires a bunch of complex things. 
2. Allow profile editing, users should be able to edit their info. Regular users should only be able to change their name. From here we should also add profile pages that other users can access, eventually we are trying to store a database of users so its easier for everyone to connect. 
3. We need comments. Just regular comments are fine
4. Its time to create a user management dashboard for admins
    - Admins should be able to access a user management dashboard through the homepage. Maybe just a button inside the profile page that leads to the dashboard. 
    - The dashboard will have sidebars for every type of feature so its easier to manage
    - The dashboard should allow for adding new admins, blocking people (block will just block them from making new posts), creating new flairs and assigning flairs to different forumboard categories (공지, 자유, etc since we'll be adding more). 
    - We also need a way to store deleted posts and comments before they are completely deleted (7 days before being permanently deleted). This way deleted posts can be undone if we have to. The dashboard should show all posts in one page.