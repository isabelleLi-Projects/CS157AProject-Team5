# Building photos

Real campus photos from Wikimedia Commons (free to use, source + license below).
These files need to be copied into `backend-v0.1/src/main/webapp/assets/buildings/`
in your local checkout before rebuilding/deploying (same as other asset photos).

| File | Building | License | Source |
|---|---|---|---|
| king_library.jpg | Dr. Martin Luther King, Jr. Library | CC BY-SA 4.0 | https://commons.wikimedia.org/wiki/File:Kinglibrary.jpg |
| boccardo_business.jpg | Boccardo Business Complex | CC BY-SA 3.0 | https://commons.wikimedia.org/wiki/File:Boccardo_business_complex.jpg |
| natural_science_building.jpg | Science Building | CC0 | https://commons.wikimedia.org/wiki/File:Natural_Science_Building_(San_Jose_State_University)_-_DSC03866.JPG |
| tower_hall.jpg | Tower Hall | CC0 | https://commons.wikimedia.org/wiki/File:Tower_Hall,_San_Jos%C3%A9_State_University_-_DSC03877.JPG |

No freely-licensed, building-specific photo was found on Wikimedia Commons for the other
buildings (Student Union, Dining Commons, Engineering, Health Building, Spartan Complex
Central, Student Services Center, Computer Center, Business Tower, Dwight Bentel Hall,
Central Classroom Building, Clark Hall) — their `buildings.photo_path` is left NULL rather
than show the wrong building's photo. If your team has its own campus photos for these, add
them the same way `AdminActionServlet` already saves spot photos.
