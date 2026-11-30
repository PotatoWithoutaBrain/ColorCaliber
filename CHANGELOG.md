# Changelog

A log of updates, features, and fixes made to ColorCaliber
Please track your progress here so that your contributions are clear
Add an entry when you changed something ya, don't forget the date
Lock in

## \[30-11-2026\] - Dash Cooldown, HUD Bar & Diamond Spawning

### Added

* Added a dash cooldown bar and status label (`DASHING...`, remaining seconds, or `DASH: READY`) to the top-left HUD in `PlayingState`.

### Changed

* Increased dash (dodge roll) cooldown (`ROLL_COOLDOWN`) from `0.10f` to `1.25f` seconds in `Player` and `WalkingAnimationTest`.
* Updated diamond spawning to keep up to 5 diamonds (`SIMULTANEOUS_DIAMONDS`) scattered across the arena at once in `ColourGridArena`.

### Fixed

* Fixed a round-transition bug where an orphaned diamond from the previous round remained on the grid and could not be picked up in `ColourGridArena`.

## \[25-11-2026\] - Sheva - Backend Database & Entity Models

### Added

* Connected Spring Boot backend to Supabase PostgreSQL via Session Pooler.
* Added JPA entity models (Player, Weapon, Score) to generate players, weapons, and scores tables with relational mappings.
* Added PlayerRepository, WeaponRepository, and ScoreRepository
* Added Weapon Seeder
  
### Changed

* Updated backend/src/main/resources/application.properties to configure Supabase datasource and import application-local.properties.

## \[25-11-2026\] - Joses - CHANGELOG.md 

### Added

* Added CHANGELOG.md to track progress and contributions.
* Added backend/ with the dependencies based on the Module 5 video

### Changed

* Restructured the repository to have two separate directories, frontend/ and backend/

### Fixed

* -

### Removed

* -
