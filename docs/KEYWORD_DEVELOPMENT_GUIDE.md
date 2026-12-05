# Keyword development guide

1. Add a clearly named business operation to `craft.business.Main` or split it into a domain-specific business class.
2. Implement page locators and synchronization in `craft.pages`; use explicit waits, not fixed sleeps.
3. Register the exact keyword in the controlled `switch` in `Main.execute`.
4. Read inputs from the provided General_Data map. Keep credentials out of logs and reports.
5. Add the keyword name to a `Business_Flow` row in the required order.
6. Add tests that drive the keyword through Run Manager and DataSheet resolution, not by calling the business method directly.

Unknown keywords fail with an explicit unsupported-keyword error. Do not map application-specific CRAFT keywords onto demo locators; create and validate the actual application page helper first.
