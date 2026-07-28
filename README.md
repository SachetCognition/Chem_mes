# Rheinwerk Chemie GmbH — Plant MES

Manufacturing Execution System for **Rheinwerk Chemie GmbH**, a fictional chemical
plant. Built on the open-source [qcadoo MES](https://qcadoo.com) platform and
rebranded with a modern chemical-industry theme (see
[`mes-application/branding/`](mes-application/branding/)).

It manages the full production lifecycle for chemical manufacturing: product
master data, technologies/BOMs, production orders and tracking, warehouse
resources and documents (GRN/IGIN/IGRN), deliveries, and maintenance.

## Quick start

Requirements: JDK 8, Maven, PostgreSQL.

1. Create a PostgreSQL database (e.g. `mes`) and configure
   `mes-application/conf/tomcat/db.properties`.
2. Build the tomcat package:

   ```bash
   mvn install -Ptomcat -DskipTests
   ```

3. Apply the Rheinwerk branding to the packaged distribution (the framework
   JSPs ship inside the `qcadoo-view` jar, so the theme is patched into the jar):

   ```bash
   ./mes-application/branding/apply-branding.sh \
       mes-application/target/tomcat-archiver/mes-application
   ```

4. Start Tomcat (a country locale is required, otherwise startup fails in
   `Currency.getInstance`):

   ```bash
   JAVA_HOME=/path/to/jdk8 \
   CATALINA_OPTS="-Xmx1536m -Duser.language=pl -Duser.country=PL" \
   mes-application/target/tomcat-archiver/mes-application/bin/startup.sh
   ```

5. Open http://localhost:8080 and log in.

## Branding

The Rheinwerk Chemie GmbH identity (display name, login page, top navigation,
screen theme) lives in [`mes-application/branding/`](mes-application/branding/)
— see its README for details. The application display name is configured via
`applicationDisplayName` in `mes-application/conf/<profile>/app.properties`.

## Upstream

Based on the qcadoo MES Community version. The commercial version is developed
and sold by [Qcadoo Limited](https://qcadoo.com/en/).

## Licensing

The code is available under the [GNU AGPLv3](LICENSE.txt).
