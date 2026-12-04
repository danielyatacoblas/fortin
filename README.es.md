# Fortín (resumen en español)

![Fortín](docs/showcase.png)

**Tu dinero, tu llave, tu teléfono.** Fortín es un gestor de gastos Android nativo (Kotlin + Jetpack Compose) para personas y freelancers que quieren controlar sus gastos **sin entregar sus datos a la nube**.

**El problema:** las apps de presupuesto piden cuenta, conexión al banco o sincronizar con un servidor. Para un freelancer eso significa pagos de clientes, alquiler y gastos personales en manos de otro.

**La propuesta: tus datos y tu llave nunca salen del chip.**
- La base de datos (Room + SQLCipher) se abre con una llave envuelta por otra que nace en **StrongBox** o en el **TEE**, no se puede exportar y exige huella o PIN en cada uso.
- La app **no tiene permiso de internet**: sin cuentas, servidores, analítica ni anuncios.
- La pantalla **Seguridad** lo demuestra: escudo animado, «certificado» de hardware a partir de key attestation y auditoría con firmas ECDSA verificadas.
- **Gemini Nano** categoriza y resume en el teléfono (etiqueta *on-device*); si el equipo no lo tiene, un motor de reglas lo hace.
- **Modo demo** con tres meses de datos de ejemplo en memoria, para probar antes de crear la bóveda.
- **Temas** claro, oscuro o del sistema, con Material You opcional en Android 12+ y contraste AA verificado por una prueba.
- **Exportar a CSV** para hojas de cálculo, autorizado con la llave de hardware y protegido contra inyección de fórmulas (avisa que el CSV no va cifrado).
- **Accesibilidad:** filtros y movimientos claros con TalkBack; esqueletos de carga en lugar de montos en cero.

**Diseño:** sistema propio en `core:designsystem` (tokens, Plus Jakarta Sans vía fuentes descargables de Play services, tema claro/oscuro, tarjeta con degradado tipo malla, filas redondeadas con baldosas pastel, botón principal negro, animaciones de Compose).

**Calidad:** 118 pruebas JVM y 13 instrumentadas en emulador Android 17 (10 pasan; 3 omitidas por diseño: Keystore sin PIN en el emulador compartido y Gemini Nano), detekt + Lint sin hallazgos, CI de GitHub Actions en cada PR, ramas `feature/* → develop → staging → main` (con `hotfix/*`) y releases etiquetadas. APK release con R8 firmado con la llave del autor. Descarga directa: [fortin.apk](https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk).

Detalle técnico, arquitectura, modelo de amenazas, cómo instalar y roadmap: [README.md](README.md).

Autor: **danielyatacoblas** — [github.com/danielyatacoblas](https://github.com/danielyatacoblas). Licencia MIT.
