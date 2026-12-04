> Draft — Daniel publishes it manually.

# Español

Las apps de presupuesto suelen pedirte una cuenta, conectar tu banco o sincronizar con la nube. Para un freelancer eso significa que los pagos de sus clientes, el alquiler y sus gastos personales terminan en el servidor de otra empresa. Por eso mucha gente simplemente no registra nada.

Por eso construí **Fortín**, una app Android nativa para controlar gastos donde tus datos y tu llave nunca salen del teléfono.

🔐 **Cómo lo cumple**
- Las llaves nacen dentro del chip seguro del teléfono (StrongBox, o el TEE si no hay StrongBox), no se pueden exportar y piden tu huella o PIN en cada uso.
- La app no tiene el permiso `INTERNET`. Sin cuentas, sin servidores, sin analítica, sin anuncios.
- La categorización y los resúmenes los hace **Gemini Nano en el propio equipo**. Si el teléfono no lo tiene, un motor de reglas toma el relevo sin que lo notes.
- La pantalla de Seguridad muestra la **key attestation** como un "certificado" del hardware: nivel de seguridad, parche del sistema y estado de arranque. Se analiza en el teléfono y se presenta como información, no como prueba.

🛠️ **Ingeniería**
- Proyecto Gradle multimódulo con convention plugins y Hilt.
- Arquitectura MVI: estado inmutable, intents sellados y efectos de una sola vez.
- 109 tests en JVM con fakes del Keystore, la biometría y el modelo.
- CI con detekt, Android Lint, tests y build en cada PR, y gitflow develop → staging → main.

Es código abierto. Si quieres verlo o probarlo:
👉 Código: https://github.com/danielyatacoblas/fortin
📱 APK directo: https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk

Puedes explorarlo con el modo demo antes de crear tu bóveda. Me encantaría leer tus comentarios.

#Android #Kotlin #JetpackCompose #Privacidad #Ciberseguridad #OnDeviceAI #GeminiNano #DesarrolloMovil

---

# English

Budgeting apps usually want an account, a bank connection or a cloud sync. For a freelancer, that means client payments, rent and personal spending sitting on somebody else's server. That's why many people don't track anything at all.

So I built **Fortín**, a native Android expense tracker where your data and your key never leave the phone.

🔐 **How it keeps that promise**
- Keys are born inside the phone's secure chip (StrongBox, or the TEE when StrongBox isn't available). They can't be exported and need your fingerprint or PIN on every use.
- The app has no `INTERNET` permission. No accounts, no servers, no analytics, no ads.
- Categorization and summaries run on **Gemini Nano on the device**. If the phone doesn't have it, a rules engine takes over seamlessly.
- The Security screen shows **key attestation** as a hardware "certificate": security level, OS patch and boot state. It's parsed on the phone and presented as information, not proof.

🛠️ **Engineering**
- Multi-module Gradle project with convention plugins and Hilt.
- MVI architecture: immutable state, sealed intents and one-shot effects.
- 109 JVM tests with fakes for the Keystore, biometrics and the model.
- CI running detekt, Android Lint, tests and a build on every PR, plus gitflow develop → staging → main.

It's open source. Take a look or try it:
👉 Code: https://github.com/danielyatacoblas/fortin
📱 Direct APK: https://github.com/danielyatacoblas/fortin/releases/latest/download/fortin.apk

You can explore it in demo mode before creating your vault. I'd love to hear your feedback.

#Android #Kotlin #JetpackCompose #Privacy #CyberSecurity #OnDeviceAI #GeminiNano #MobileDevelopment
