SUMMARY = "Vacuula - local server for Neato robot vacuums"
DESCRIPTION = "Revives Neato robot vacuums by running a local server in place of the vendor cloud; ships the web UI built from app/ and the Python server."
HOMEPAGE = "https://github.com/vacuula/vacuula"
LICENSE = "AGPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=4ae09d45eac4aa08d013b5f2e01c67f6"

SRC_URI = "https://github.com/vacuula/vacuula/archive/refs/tags/v${PV}.tar.gz \
           npmsw://${THISDIR}/files/npm-shrinkwrap.json;dev=1 \
           file://vacuula.init \
           file://vacuula.service \
           file://vacuula-server \
           file://vacuula.env \
          "
SRC_URI[sha256sum] = "c5a95631223469735bb85812425df41f16490e244674f9b4c866f36b55e2fc86"

# The build follows build/lxc/lxc-setup.sh, upstream's standalone install
# script: build the frontend with vite, install the server sources below
# /srv/vacuula and let the service start the whole thing.
#
# The frontend dependencies come from Yocto's npmsw fetcher through
# files/npm-shrinkwrap.json. The shrinkwrap is generated from app/package.json
# with npm and pins the same package versions that upstream's pnpm lock
# resolves. The fetcher downloads every tarball into DL_DIR and unpacks them
# into ${S}/node_modules, so do_compile neither runs pnpm/npm nor needs the
# npm registry.
#
# Two parts of that script are not reproduced here:
# - uv sync. Upstream resolves the exact versions pinned in uv.lock with uv;
#   on the target the dependencies are the distro packages, so they come from
#   RDEPENDS instead. The sources carry no Python 3.13+ syntax, so running on
#   the python3 of the tree is fine.
# - the virtualenv. constants.py derives DATA_DIR from sys.prefix's parent
#   inside a venv, and from the working directory otherwise. Running from
#   /srv/vacuula without a venv yields the same paths upstream ends up with.
S = "${WORKDIR}/vacuula-${PV}"
INSTALL_DIR = "/srv/vacuula"

DEPENDS += "nodejs-native"

RDEPENDS:${PN} += "python3-core python3-sqlalchemy python3-alembic python3-numpy \
                   python3-pillow python3-zeroconf python3-greenlet python3-ifaddr \
                   python3-mako python3-markupsafe python3-typing-extensions \
                   python3-tzlocal tzdata openssl"

inherit update-rc.d ${@bb.utils.contains('DISTRO_FEATURES', 'systemd', 'systemd', '', d)}

INITSCRIPT_NAME = "vacuula"
INITSCRIPT_PARAMS = "defaults 84"

SYSTEMD_SERVICE:${PN} = "${@bb.utils.contains('DISTRO_FEATURES', 'systemd', 'vacuula.service', '', d)}"
SYSTEMD_AUTO_ENABLE = "enable"

do_compile () {
	cd ${S}/app

	# The npmsw fetcher has already unpacked the locked dependencies into
	# ${S}/node_modules. Invoking vite directly keeps the build offline and
	# avoids npm/pnpm engine checks; the node version only produces a warning.
	if [ ! -f ${S}/node_modules/vite/bin/vite.js ]; then
		bbfatal "frontend dependencies were not unpacked by the npmsw fetcher"
	fi

	node ${S}/node_modules/vite/bin/vite.js build

	if [ ! -f ${S}/app/dist/index.html ]; then
		bbfatal "frontend build produced no dist/index.html"
	fi
}

do_install () {
	install -d ${D}${INSTALL_DIR}
	install -d ${D}${INSTALL_DIR}/data

	cp -r ${S}/server/src ${D}${INSTALL_DIR}/src
	cp -r ${S}/server/migrations ${D}${INSTALL_DIR}/migrations
	install -m 0644 ${S}/server/alembic.ini ${D}${INSTALL_DIR}/alembic.ini

	install -d ${D}${INSTALL_DIR}/ssl
	install -m 0644 ${S}/server/ssl/vacuula.cnf ${D}${INSTALL_DIR}/ssl/vacuula.cnf

	cp -r ${S}/app/dist ${D}${INSTALL_DIR}/web

	# Same generated version file lxc-setup.sh writes.
	printf 'APP_VERSION = "%s"\n# version is set by the build process\n' "${PV}" \
		> ${D}${INSTALL_DIR}/src/vacuula_server/_build_version.py

	# The venv-independent entry point.
	install -d ${D}${bindir}
	install -m 0755 ${WORKDIR}/vacuula-server ${D}${bindir}/vacuula-server

	if ${@bb.utils.contains('DISTRO_FEATURES', 'systemd', 'true', 'false', d)}; then
	    install -d ${D}${systemd_system_unitdir}
	    install -m 0644 ${WORKDIR}/vacuula.service ${D}${systemd_system_unitdir}/vacuula.service
	else
	    install -d ${D}${sysconfdir}/init.d
	    install -m 0755 ${WORKDIR}/vacuula.init ${D}${sysconfdir}/init.d/vacuula
	fi
	install -m 0644 ${WORKDIR}/vacuula.env ${D}${sysconfdir}/vacuula.env
}

FILES:${PN} = "${INSTALL_DIR} ${bindir}/vacuula-server \
               ${sysconfdir}/vacuula.env \
               ${@bb.utils.contains('DISTRO_FEATURES', 'systemd', '${systemd_system_unitdir}/vacuula.service', '${sysconfdir}/init.d/vacuula', d)}"
