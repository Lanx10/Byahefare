# ByaheFare — Offline Route-Based Fare Calculator & Ticketing System

ByaheFare is a 100% offline Android application (Kotlin + Jetpack Compose + Room SQLite) designed for provincial bus fare calculation, route and place administration, corridor grouping, and local ticket generation using Philippine Peso (`₱`) per kilometer rates.

## Architecture & Offline Guarantee

- **100% Local SQLite Storage (Room)**: All places, routes, ordered route stops, route groups, fare configurations, passenger categories, and issued tickets are stored locally in `byahefare_offline.db`. No cloud SDKs, remote databases, or internet permissions are used.
- **Clean MVVM + Repository Layers**:
  - `com.example.data.local`: Normalized Room entities, foreign keys, `BigDecimal` TypeConverters, DAOs, and first-launch `DatabaseSeeder`.
  - `com.example.domain`: `FareCalculatorEngine` (exact `BigDecimal` arithmetic), `MoneyFormatter`, and `BackupSerializer` (offline JSON export/import with SHA-256 integrity verification).
  - `com.example.data.repository`: `TransitRepository` enforcing transactional writes (`withTransaction`) and referential consistency checks.
  - `com.example.ui`: Adaptive Jetpack Compose UI (`NavigationBar` on phones, `NavigationRail` on tablets/desktops).

## Normalized Database Schema

1. `places` (`placeId` PK, unique `placeName`, `municipalityCity`, `province`, `registeredKm`, `description`, `isActive`)
2. `routes` (`routeId` PK, `routeCode`, `routeName`, `originName`, `destinationName`, `totalDistanceKm`, optional `pesoPerKmRate`, `isActive`)
3. `route_stops` (`stopId` PK, `routeId` FK -> `routes`, `placeId` FK -> `places`, `stopSequence`, `routeKmPosition`) — junction table supporting reusable places across multiple routes with route-relative kilometer positions.
4. `route_groups` (`groupId` PK, `groupName`, `description`)
5. `route_group_assignments` (`groupId`, `routeId` composite PK) — junction table grouping routes without duplicating route rows.
6. `fare_configurations` (singleton `configId = 1`: `defaultPesoPerKm`, `minimumFare`, `roundingMethod`, `currencyCode`, `currencySymbol`, ticket header/prefix/footer).
7. `passenger_categories` (`categoryId` PK, `name`, `discountPercent`, `isActive`, `isDefault`)
8. `tickets` (`ticketId` PK, unique `ticketNumber`, `routeId` nullable FK with `SET_NULL`, immutable route/stop/fare calculation snapshots).

## Fare Calculation Rules

1. Origin and Destination must belong to the selected active route, with `destination.stopSequence > origin.stopSequence` and `destinationKm > originKm`.
2. `distanceKm = destinationKm - originKm` using route-specific `routeKmPosition`.
3. `effectiveRate = route.pesoPerKmRate ?: config.defaultPesoPerKm`.
4. `baseFare = max(distanceKm * effectiveRate, config.minimumFare)`.
5. `discountAmount = baseFare * (discountPercent / 100)` (half-up to 2 decimals).
6. `finalFarePerPassenger = applyRounding(baseFare - discountAmount, config.roundingMethod)`.
7. `totalAmount = finalFarePerPassenger * passengerCount`.

## Local Backup & Restore

In **Settings → Local Backup & Restore**, administrators can export all database tables to a local `.json` file via Android's Storage Access Framework (`CreateDocument`) and restore from a backup file (`OpenDocument`) with SHA-256 checksum validation, referential integrity verification, and a confirmation preview dialog prior to overwriting local records.
