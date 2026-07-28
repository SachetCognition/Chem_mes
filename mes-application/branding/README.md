# Rheinwerk Chemie GmbH branding

Modern UI theme that rebrands the MES as **Rheinwerk Chemie GmbH**, a fictional
chemical plant. Palette: primary `#004A96`, dark `#00305F`, accent `#21A0D2`,
green `#65AC1E`.

Contents:

- `rheinwerk-theme.jspf` – shared brand stylesheet included by the login page,
  the main frame, and every CRUD screen (window headers, ribbon, grid headers,
  scrollbars, top navigation).
- `patch_jsps.py` – applies the branding edits to `login.jsp`, `main.jsp` and
  `crudView.jsp` (replaces the stock logo images with the Rheinwerk brand block
  and injects the theme include).
- `apply-branding.sh` – patches a packaged tomcat distribution.

## Why the jar is patched

The framework JSPs (`login.jsp`, `main.jsp`, `crudView.jsp`) ship inside the
`qcadoo-view` jar and are re-extracted into `webapps/ROOT/WEB-INF/jsp` on every
application start, overwriting any edits made to the extracted files. The
branding therefore has to be applied to the jar itself.

## Usage

After building the tomcat package (`mvn install -Ptomcat -DskipTests`):

```bash
./mes-application/branding/apply-branding.sh \
    mes-application/target/tomcat-archiver/mes-application
```

The application display name is set via `applicationDisplayName` in
`mes-application/conf/<profile>/app.properties`.
