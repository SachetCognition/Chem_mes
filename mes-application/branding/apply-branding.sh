#!/usr/bin/env bash
# Applies the Rheinwerk Chemie GmbH branding to a packaged tomcat distribution.
#
# The login/main/crud JSPs live inside the qcadoo-view jar and are re-extracted
# into webapps/ROOT/WEB-INF/jsp on every application start, so editing the
# extracted files is not durable. This script patches the JSPs inside the jar
# itself and adds the shared brand stylesheet (rheinwerk-theme.jspf).
#
# Usage: ./apply-branding.sh /path/to/target/tomcat-archiver/mes-application
set -euo pipefail

TOMCAT_DIR="${1:?usage: $0 <tomcat mes-application dir>}"
LIB_DIR="$TOMCAT_DIR/webapps/ROOT/WEB-INF/lib"
JAR="$(ls "$LIB_DIR"/qcadoo-view-*.jar | head -1)"
HERE="$(cd "$(dirname "$0")" && pwd)"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

cd "$WORK"
unzip -o -q "$JAR" \
    "WEB-INF/jsp/qcadooView/login.jsp" \
    "WEB-INF/jsp/qcadooView/main.jsp" \
    "WEB-INF/jsp/crud/crudView.jsp"

mkdir -p WEB-INF/jsp/brand
cp "$HERE/rheinwerk-theme.jspf" WEB-INF/jsp/brand/

python3 "$HERE/patch_jsps.py" "$WORK/WEB-INF/jsp"

[ -f "$JAR.orig" ] || cp "$JAR" "$JAR.orig"
zip -q "$JAR" \
    WEB-INF/jsp/qcadooView/login.jsp \
    WEB-INF/jsp/qcadooView/main.jsp \
    WEB-INF/jsp/crud/crudView.jsp \
    WEB-INF/jsp/brand/rheinwerk-theme.jspf

# force JSP recompilation
rm -rf "$TOMCAT_DIR/work/Catalina"

echo "Branding applied to $JAR (backup at $JAR.orig)."
