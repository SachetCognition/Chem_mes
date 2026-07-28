#!/usr/bin/env python3
"""Apply Rheinwerk Chemie branding edits to qcadoo-view JSPs."""
import io, sys, os

base = sys.argv[1] if len(sys.argv) > 1 else "/home/ubuntu/mes_demo/branding/jarpatch/WEB-INF/jsp"

INCLUDE = '<%@ include file="/WEB-INF/jsp/brand/rheinwerk-theme.jspf" %>'

LOGIN_STYLE = INCLUDE + """
        <style type="text/css">
            body.text-center {
                background: linear-gradient(135deg, #00305F 0%, #004A96 55%, #0A5CAD 100%) !important;
                min-height: 100vh;
            }
            .loginContainer {
                background: #ffffff;
                border-radius: 12px;
                box-shadow: 0 18px 50px rgba(0, 20, 45, 0.45);
                padding: 34px 38px 26px;
                max-width: 400px;
                margin: 8vh auto 0;
            }
            .rwLoginBrand { margin-bottom: 22px; }
            .rwLoginBrand .rwMark {
                display: inline-block;
                width: 16px; height: 16px;
                background: #21A0D2;
                box-shadow: 5px 5px 0 #65AC1E;
                margin-bottom: 12px;
            }
            .rwLoginBrand .rwName {
                font-size: 24px;
                font-weight: 700;
                color: #00305F;
                letter-spacing: 0.5px;
            }
            .rwLoginBrand .rwSub {
                font-size: 11px;
                letter-spacing: 3px;
                text-transform: uppercase;
                color: #6b8aa8;
                margin-top: 3px;
            }
            .loginContainer h1 {
                font-size: 15px !important;
                color: #5a7a99;
            }
            .loginContainer .form-control {
                border-radius: 8px;
                border: 1px solid #c7d6e5;
                padding: 12px;
                height: auto;
            }
            .loginContainer .form-control:focus {
                border-color: #21A0D2;
                box-shadow: 0 0 0 3px rgba(33, 160, 210, 0.2);
            }
            #loginButton {
                background: #004A96 !important;
                border-color: #004A96 !important;
                border-radius: 8px;
                font-weight: 600;
                letter-spacing: 0.5px;
            }
            #loginButton:hover { background: #00305F !important; }
        </style>"""

LOGIN_BRAND = """<div class="rwLoginBrand">
                    <div><span class="rwMark"></span></div>
                    <div class="rwName">RHEINWERK CHEMIE</div>
                    <div class="rwSub">GmbH &middot; Manufacturing Execution System</div>
                </div>"""

MAIN_BRAND = """<div class="rwBrand" onclick="windowController.goToDashboard()">
                            <div class="rwBrandName"><span class="rwSquare"></span>RHEINWERK CHEMIE</div>
                            <div class="rwBrandSub">GmbH &middot; Plant MES</div>
                        </div>"""

def patch(path, subs):
    with io.open(path, encoding="utf-8") as f:
        s = f.read()
    for old, new in subs:
        if new in s:
            continue
        assert old in s, "pattern not found in %s: %r" % (path, old[:60])
        s = s.replace(old, new, 1)
    with io.open(path, "w", encoding="utf-8") as f:
        f.write(s)
    print("patched", path)

# login.jsp
patch(os.path.join(base, "qcadooView/login.jsp"), [
    ("</head>", "    " + LOGIN_STYLE + "\n    </head>"),
    ('<img class="logo mb-4" src="${logoPath}" alt="Logo"/>', LOGIN_BRAND),
])

# main.jsp
patch(os.path.join(base, "qcadooView/main.jsp"), [
    ('<link rel="shortcut icon" href="/qcadooView/public/img/core/icons/favicon.png">',
     '<link rel="shortcut icon" href="/qcadooView/public/img/core/icons/favicon.png">\n\n        ' + INCLUDE),
    ('''<img src="${logoPath}" class="logoDark" alt="qcadoo logo" onclick="windowController.goToDashboard()">
                        <img src="${logoWhitePath}" class="logoWhite" alt="qcadoo logo" onclick="windowController.goToDashboard()">''',
     MAIN_BRAND),
])

# crudView.jsp - inject include before first jquery script in the non-compressed branch
patch(os.path.join(base, "crud/crudView.jsp"), [
    ('/qcadooView/public/css/custom.css?ver=', '/qcadooView/public/css/custom.css?ver='),  # sanity no-op
])
with io.open(os.path.join(base, "crud/crudView.jsp"), encoding="utf-8") as f:
    s = f.read()
if INCLUDE not in s:
    idx = s.index("</head>")
    s = s[:idx] + "\t" + INCLUDE + "\n" + s[idx:]
    with io.open(os.path.join(base, "crud/crudView.jsp"), "w", encoding="utf-8") as f:
        f.write(s)
print("patched crudView.jsp")
