SUMMARY = "Domoticz plugin: PyPluginStore plugin store manager"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=d32239bcb673463ab874e80d47fae504"

SRC_URI = "git://github.com/adrighem/PyPluginStore.git;protocol=https;branch=master"
SRCREV = "c7f4805a0dd275879d9376c7b407e87e65d24765"

S = "${WORKDIR}/git"

do_install() {
    install -d ${D}${localstatedir}/lib/domoticz/plugins/00-PyPluginStore
    cp -r ${S}/* ${D}${localstatedir}/lib/domoticz/plugins/00-PyPluginStore/
    rm -rf ${D}${localstatedir}/lib/domoticz/plugins/00-PyPluginStore/.git
}

FILES:${PN} += "${localstatedir}/lib/domoticz/plugins/*PyPluginStore"

RDEPENDS:${PN} += "domoticz python3 git"

inherit allarch