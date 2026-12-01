SUMMARY = "Domoticz plugin: Personal Weather Station (PWS) data directly from your station"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=c4015d196cae4b60f66dd789716f4af4"

SRC_URI = "git://github.com/kovariktomas/Domoticz-PWS-Plugin.git;protocol=https;branch=master"
# Pinned to master as of 2026-11-14.
SRCREV = "0d9d7ad997b344e949cabb04c02f78d8bb2868e8"

S = "${WORKDIR}/git"

do_install() {
    install -d ${D}${localstatedir}/lib/domoticz/plugins/Domoticz-PWS-Plugin
    cp -r ${S}/* ${D}${localstatedir}/lib/domoticz/plugins/Domoticz-PWS-Plugin/
    rm -rf ${D}${localstatedir}/lib/domoticz/plugins/Domoticz-PWS-Plugin/.git
}

FILES:${PN} += "${localstatedir}/lib/domoticz/plugins/Domoticz-PWS-Plugin"

RDEPENDS:${PN} += "domoticz python3"

inherit allarch