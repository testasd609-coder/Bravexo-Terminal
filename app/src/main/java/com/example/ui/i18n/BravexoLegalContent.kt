package com.example.ui.i18n

import androidx.compose.runtime.Immutable

enum class LegalDocumentType {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE
}

@Immutable
data class LegalSection(
    val number: String,
    val title: String,
    val body: String
)

@Immutable
data class LegalDocumentContent(
    val type: LegalDocumentType,
    val badge: String,
    val title: String,
    val versionLabel: String,
    val intro: String,
    val sections: List<LegalSection>,
    val footerContact: String
)

const val LEGAL_DOCUMENTS_VERSION = "1.0"

fun legalDocumentFor(type: LegalDocumentType, language: AppLanguage): LegalDocumentContent {
    val resolved = if (language == AppLanguage.AUTO) AppLanguage.EN else language
    return when (type) {
        LegalDocumentType.PRIVACY_POLICY -> privacyPolicyFor(resolved)
        LegalDocumentType.TERMS_OF_SERVICE -> termsOfServiceFor(resolved)
    }
}

private fun privacyPolicyFor(language: AppLanguage): LegalDocumentContent = when (language) {
    AppLanguage.PL -> LegalDocumentContent(
        type = LegalDocumentType.PRIVACY_POLICY,
        badge = "POLITYKA PRYWATNOSCI • RODO",
        title = "Polityka Prywatnosci Bravexo Terminal",
        versionLabel = "Wersja $LEGAL_DOCUMENTS_VERSION",
        intro = "Niniejsza Polityka Prywatnosci wyjasnia, jakie dane przetwarzamy w aplikacji Bravexo Terminal, w jakim celu sa one zapisywane oraz jakie prawa przysluguja Ci na gruncie RODO.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Administrator Danych i Kontakt",
                body = "Administratorem Twoich danych osobowych jest Bravexo Terminal. We wszystkich sprawach zwiazanych z ochrona prywatnosci, realizacja praw RODO oraz obsluga konta mozesz skontaktowac sie z nami bezposrednio pod adresem e-mail: kontakt@bravexo.pl."
            ),
            LegalSection(
                number = "02",
                title = "Zakres Przetwarzanych Danych",
                body = "Podczas korzystania z aplikacji z logowaniem Google przetwarzamy nastepujace dane:\n" +
                    "- Dane z Google Sign-In: adres e-mail, imie lub nazwa profilu, adres URL zdjecia profilowego oraz unikalny identyfikator uzytkownika (UID).\n" +
                    "- Dane symulacji paper trading zapisywane w bazie Firebase Firestore: wirtualny portfel (salda SOL/USDC), historia symulowanych transakcji, otwarte pozycje, wynik rankingowy, zapisane ustawienia profilu oraz rejestr akceptacji regulaminu."
            ),
            LegalSection(
                number = "03",
                title = "Cel Przetwarzania i Podwykonawcy",
                body = "Twoje dane przetwarzamy wylacznie w celu zapewnienia poprawnego dzialania aplikacji Bravexo Terminal, uwierzytelniania konta, synchronizacji postepow symulacji w chmurze oraz obslugi wnioskow o dostep. Infrastrukture chmurowa i logowanie dostarczaja wylacznie zaufani podwykonawcy technologiczni: Google LLC / Firebase (Firebase Authentication oraz Cloud Firestore). Nie sprzedajemy danych osobowych podmiotom trzecim."
            ),
            LegalSection(
                number = "04",
                title = "Pamiec Lokalna i Tokeny Sesyjne (Brak Cookies Reklamowych)",
                body = "Bravexo Terminal jest natywna aplikacja mobilna i nie wykorzystuje ciasteczek reklamowych, pikselowych ani sledzacych. Aplikacja korzysta wylacznie z niezbednej pamieci lokalnej urzadzenia (SQLite/Room, SharedPreferences) oraz technicznych tokenow sesyjnych wymaganych do utrzymania logowania Google i szybkiego wyswietlania interfejsu."
            ),
            LegalSection(
                number = "05",
                title = "Twoje Prawa (RODO / GDPR)",
                body = "Przysluguje Ci pelne prawo dostepu do swoich danych osobowych, ich sprostowania (np. edycji nazwy profilu i @handle w aplikacji), ograniczenia przetwarzania oraz prawo do bycia zapomnianym.\n" +
                    "Mozesz trwale i natychmiastowo usunac swoje konto wraz ze wszystkimi danymi w chmurze Firestore i pamieci lokalnej bezposrednio w aplikacji: Profil -> Ustawienia -> Strefa Niebezpieczna -> Usun konto. W razie pytan napisz na kontakt@bravexo.pl."
            )
        ),
        footerContact = "Kontakt w sprawach prywatnosci: kontakt@bravexo.pl"
    )

    AppLanguage.DE -> LegalDocumentContent(
        type = LegalDocumentType.PRIVACY_POLICY,
        badge = "DATENSCHUTZ • DSGVO",
        title = "Datenschutzerklarung — Bravexo Terminal",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "Diese Datenschutzerklarung beschreibt, welche Daten Bravexo Terminal verarbeitet, warum sie in der Cloud gespeichert werden und welche Rechte dir gemass DSGVO zustehen.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Verantwortlicher & Kontakt",
                body = "Verantwortlicher fur die Datenverarbeitung ist Bravexo Terminal. Bei Fragen zum Datenschutz, zur Ausubung deiner DSGVO-Rechte oder zu deinem Konto kontaktiere uns unter: kontakt@bravexo.pl."
            ),
            LegalSection(
                number = "02",
                title = "Umfang der verarbeiteten Daten",
                body = "Bei der Anmeldung mit Google verarbeitet die App folgende Daten:\n" +
                    "- Google Sign-In Daten: E-Mail-Adresse, Profilname, Profilbild-URL sowie deine eindeutige Benutzer-ID (UID).\n" +
                    "- Paper-Trading-Simulationsdaten in Firebase Firestore: virtuelles Wallet (SOL/USDC), simulierte Transaktionshistorie, Profil- und App-Einstellungen, Ranglistenwerte sowie dein Zustimmungsprotokoll."
            ),
            LegalSection(
                number = "03",
                title = "Zweck & Auftragsverarbeiter",
                body = "Die Daten werden ausschliesslich fur den Betrieb von Bravexo Terminal, die Authentifizierung und die Cloud-Synchronisierung deines Kontos genutzt. Als technische Dienstleister kommen ausschliesslich Google / Firebase (Firebase Authentication und Cloud Firestore) zum Einsatz. Es erfolgt kein Verkauf deiner Daten an Dritte."
            ),
            LegalSection(
                number = "04",
                title = "Lokaler Speicher & Sitzungs-Token (Keine Werbe-Cookies)",
                body = "Bravexo Terminal verwendet keine Werbe- oder Tracking-Cookies. Die App nutzt ausschliesslich technisch notwendigen lokalen Geratespeicher und Sitzungs-Token, um deine Google-Anmeldung und App-Einstellungen stabil zu halten."
            ),
            LegalSection(
                number = "05",
                title = "Deine Rechte (DSGVO)",
                body = "Du hast jederzeit das Recht auf Auskunft, Berichtigung deiner Daten sowie auf vollstandige Loschung deines Kontos direkt in der App unter Profil -> Einstellungen -> Gefahrenzone -> Konto loschen. Dadurch werden deine Cloud-Daten in Firestore, der lokale Cache und dein Firebase-Auth-Konto dauerhaft entfernt."
            )
        ),
        footerContact = "Datenschutz-Kontakt: kontakt@bravexo.pl"
    )

    AppLanguage.ES -> LegalDocumentContent(
        type = LegalDocumentType.PRIVACY_POLICY,
        badge = "PRIVACIDAD • RGPD",
        title = "Politica de Privacidad — Bravexo Terminal",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "Esta Politica de Privacidad explica que datos procesa Bravexo Terminal, con que finalidad se guardan en la nube y cuales son tus derechos bajo el RGPD.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Responsable de Datos y Contacto",
                body = "El responsable del tratamiento es Bravexo Terminal. Para cualquier consulta relacionada con tu privacidad, derechos RGPD o cuenta, escribenos a: kontakt@bravexo.pl."
            ),
            LegalSection(
                number = "02",
                title = "Datos que Recopilamos",
                body = "Al iniciar sesion con Google, procesamos los siguientes datos:\n" +
                    "- Datos de Google Sign-In: correo electronico, nombre de perfil, foto de perfil y tu identificador unico (UID).\n" +
                    "- Datos de simulacion paper trading en Firebase Firestore: cartera virtual (saldos SOL/USDC), historial de operaciones simuladas, ajustes de usuario, clasificacion y registro de consentimiento legal."
            ),
            LegalSection(
                number = "03",
                title = "Finalidad y Proveedores Tecnologicos",
                body = "Tus datos se utilizan exclusivamente para el funcionamiento de Bravexo Terminal y la sincronizacion de tu cuenta en la nube mediante los servicios de Google / Firebase (Firebase Authentication y Cloud Firestore). Nunca vendemos datos personales a terceros."
            ),
            LegalSection(
                number = "04",
                title = "Almacenamiento Local y Tokens de Sesion",
                body = "Bravexo Terminal no utiliza cookies publicitarias ni de rastreo. La aplicacion emplea unicamente almacenamiento local esencial y tokens tecnicos de sesion necesarios para mantener tu inicio de sesion activo."
            ),
            LegalSection(
                number = "05",
                title = "Tus Derechos (RGPD)",
                body = "Tienes derecho de acceso, rectificacion y supresion completa de tus datos. Puedes eliminar permanentemente tu cuenta y todo tu historial directamente desde Perfil -> Ajustes -> Zona de Peligro -> Eliminar cuenta, o contactarnos en kontakt@bravexo.pl."
            )
        ),
        footerContact = "Contacto de privacidad: kontakt@bravexo.pl"
    )

    else -> LegalDocumentContent(
        type = LegalDocumentType.PRIVACY_POLICY,
        badge = "PRIVACY POLICY • GDPR",
        title = "Bravexo Terminal Privacy Policy",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "This Privacy Policy explains what information Bravexo Terminal processes, how it is stored in the cloud, and your rights under GDPR.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Data Controller & Contact",
                body = "The data controller for this application is Bravexo Terminal. For any privacy inquiries, GDPR requests, or account support, contact us directly at: kontakt@bravexo.pl."
            ),
            LegalSection(
                number = "02",
                title = "Scope of Data Collected",
                body = "When you sign in with Google, we process the following data:\n" +
                    "- Google Sign-In identity data: email address, profile display name, profile photo URL, and unique user identifier (UID).\n" +
                    "- Paper-trading simulation data stored in Firebase Firestore: virtual wallet balances (SOL/USDC), simulated trade history, leaderboard stats, app preferences, and your legal consent record."
            ),
            LegalSection(
                number = "03",
                title = "Purpose & Sub-processors",
                body = "Your data is used strictly to operate Bravexo Terminal, authenticate your account, and synchronize your paper-trading progress in the cloud via Google / Firebase services (Firebase Authentication and Cloud Firestore). We never sell your personal data to third parties."
            ),
            LegalSection(
                number = "04",
                title = "Essential Local Storage & Session Tokens",
                body = "Bravexo Terminal does not use advertising or cross-app tracking cookies. The app uses strictly necessary on-device local storage and technical session tokens solely to keep you signed in and preserve local preferences."
            ),
            LegalSection(
                number = "05",
                title = "Your GDPR Rights & Account Deletion",
                body = "You have the right to access your personal data, rectify inaccurate details (such as editing your display name and handle), and permanently delete your account at any time directly inside the app under Profile -> Settings -> Danger Zone -> Delete Account. Deletion permanently erases your Firestore records, local cache, and Firebase Authentication account."
            )
        ),
        footerContact = "Privacy contact: kontakt@bravexo.pl"
    )
}

private fun termsOfServiceFor(language: AppLanguage): LegalDocumentContent = when (language) {
    AppLanguage.PL -> LegalDocumentContent(
        type = LegalDocumentType.TERMS_OF_SERVICE,
        badge = "REGULAMIN • PAPER TRADING",
        title = "Regulamin Swiadczenia Uslug (Terms of Service)",
        versionLabel = "Wersja $LEGAL_DOCUMENTS_VERSION",
        intro = "Korzystajac z Bravexo Terminal, akceptujesz ponizsze zasady. Przed rozpoczeciem korzystania z symulatora zapoznaj sie z zastrzezeniami dotyczacymi wirtualnego charakteru transakcji.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Wylacznie Paper Trading — Brak Doradztwa Finansowego",
                body = "Bravexo Terminal jest wylacznie edukacyjnym symulatorem handlu (Paper Trading Only). Wszystkie salda (SOL, USDC, tokeny oraz akcje) i transakcje w aplikacji sa w 100% wirtualne i nie maja zadnej wartosci pienieznej. Historyczne ani symulowane wyniki w aplikacji nie gwarantuja podobnych rezultatow na realnym rynku. Bravexo Terminal nie swiadczy uslug doradztwa inwestycyjnego, finansowego, podatkowego ani maklerskiego (Not Financial Advice)."
            ),
            LegalSection(
                number = "02",
                title = "Dane Rynkowe i Brak Powiazan (Pump.fun / TradingView)",
                body = "Prezentowane w symulatorze notowania memecoinow i rynkow akcji pochodza z publicznych zrodel danych i maja charakter wylacznie pogladowy. Nie gwarantujemy ich pelnej dokladnosci, ciaglosci ani braku opoznien. Bravexo Terminal jest niezaleznym projektem i nie jest oficjalnie powiazany, wspierany ani stowarzyszony z Pump.fun, TradingView ani zadna gielda kryptowalut czy domem maklerskim."
            ),
            LegalSection(
                number = "03",
                title = "Funkcje w Budowie (Under Construction)",
                body = "Elementy interfejsu oznaczone jako \"w budowie\", \"wkrotce\" lub \"niedostepne\" — w szczegolnosci opcja Open Live Account oraz Normal Trading — sa nieaktywne, maja charakter wylacznie pogladowy i nie umozliwiaja obrotu prawdziwymi srodkami ani otwarcia realnego rachunku inwestycyjnego."
            ),
            LegalSection(
                number = "04",
                title = "Zasady Korzystania z Konta i Zabezpieczenia",
                body = "Zobowiazujesz sie korzystac z aplikacji uczciwie. Zastrzegamy sobie prawo do czasowego lub trwalego zablokowania dostepu do konta w przypadku wykrycia naduzyc technicznych, w szczegolnosci automatyzacji (botowania), prob obchodzenia zabezpieczen, manipulowania rankingiem lub spamowania zapytaniami do bazy Firebase Firestore."
            ),
            LegalSection(
                number = "05",
                title = "Trwale Usuniecie Konta",
                body = "W kazdej chwili mozesz zrezygnowac z korzystania z aplikacji i trwale usunac swoje konto. W tym celu przejdz do zakladki Profil -> Ustawienia -> Strefa Niebezpieczna -> Usun konto i potwierdz operacje. Usuniecie konta nieodwracalnie kasuje Twoj profil, ranking i historie z chmury Firestore oraz konto Firebase Auth. W razie problemow skontaktuj sie z nami: kontakt@bravexo.pl."
            )
        ),
        footerContact = "Administrator: Bravexo Terminal • kontakt@bravexo.pl"
    )

    AppLanguage.DE -> LegalDocumentContent(
        type = LegalDocumentType.TERMS_OF_SERVICE,
        badge = "NUTZUNGSBEDINGUNGEN • PAPER TRADING",
        title = "Nutzungsbedingungen (Terms of Service)",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "Mit der Nutzung von Bravexo Terminal stimmst du den folgenden Bedingungen zu. Bitte lies insbesondere die Hinweise zum virtuellen Paper Trading sorgfaltig.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Nur Paper Trading — Keine Finanzberatung",
                body = "Bravexo Terminal ist ausschliesslich ein Bildungssimulator (Paper Trading Only). Alle Guthaben, Token, Aktien und Trades sind rein virtuell und besitzen keinen realen Geldwert. Ergebnisse in der Simulation sind keine Garantie fur reale Marktergebnisse. Die App bietet weder Anlageberatung noch Makler- oder Finanzdienstleistungen (Not Financial Advice)."
            ),
            LegalSection(
                number = "02",
                title = "Marktdaten & Keine offizielle Partnerschaft",
                body = "Angezeigte Kurs- und Marktdaten fur Memecoins und Aktien dienen ausschliesslich der Simulation. Wir ubernehmen keine Gewahr fur Genauigkeit, Vollstandigkeit oder Verzogerungsfreiheit. Bravexo Terminal ist ein unabhangiges Projekt und steht in keiner offiziellen Verbindung oder Partnerschaft mit Pump.fun oder TradingView."
            ),
            LegalSection(
                number = "03",
                title = "Funktionen im Aufbau (Under Construction)",
                body = "Bereiche, die als \"In Arbeit\" oder \"Bald\" gekennzeichnet sind — einschliesslich Open Live Account und Normal Trading — sind derzeit inaktiv, dienen nur der Vorschau und ermoglichen keinen Handel mit echtem Geld."
            ),
            LegalSection(
                number = "04",
                title = "Kontoregeln & Schutz vor Missbrauch",
                body = "Bei technischem Missbrauch — insbesondere Botting, automatisiertem Scraping, Manipulation der Rangliste oder Spammen von Datenbankanfragen — behalten wir uns das Recht vor, den Zugang vorubergehend oder dauerhaft zu sperren."
            ),
            LegalSection(
                number = "05",
                title = "Konto dauerhaft loschen",
                body = "Du kannst dein Konto jederzeit dauerhaft loschen unter Profil -> Einstellungen -> Gefahrenzone -> Konto loschen. Dabei werden dein Firestore-Profil, deine Daten, der lokale Speicher sowie dein Firebase-Auth-Konto unwiderruflich entfernt. Kontakt: kontakt@bravexo.pl."
            )
        ),
        footerContact = "Betreiber: Bravexo Terminal • kontakt@bravexo.pl"
    )

    AppLanguage.ES -> LegalDocumentContent(
        type = LegalDocumentType.TERMS_OF_SERVICE,
        badge = "TERMINOS DE SERVICIO • PAPER TRADING",
        title = "Terminos de Servicio (Terms of Service)",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "Al utilizar Bravexo Terminal aceptas las siguientes condiciones. Lee atentamente el aviso sobre el caracter exclusivamente virtual del simulador.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Solo Paper Trading — Sin Asesoramiento Financiero",
                body = "Bravexo Terminal es exclusivamente un simulador educativo (Paper Trading Only). Todos los fondos, tokens, acciones y operaciones son virtuales y no tienen valor monetario real. Los resultados obtenidos en la simulacion no garantizan resultados en el mercado real. La aplicacion no ofrece asesoramiento de inversion ni servicios de corretaje (Not Financial Advice)."
            ),
            LegalSection(
                number = "02",
                title = "Datos de Mercado y Sin Afiliacion",
                body = "No garantizamos la exactitud, disponibilidad continua ni ausencia de retrasos en los datos de mercado mostrados (acciones y memecoins). Bravexo Terminal es un proyecto independiente y no tiene afiliacion ni asociacion oficial con Pump.fun ni con TradingView."
            ),
            LegalSection(
                number = "03",
                title = "Funciones en Construccion",
                body = "Las funciones marcadas como \"En construccion\" o \"Pronto\" — incluida la opcion Open Live Account y Normal Trading — estan inactivas, son meramente ilustrativas y no permiten operar con dinero real."
            ),
            LegalSection(
                number = "04",
                title = "Reglas de la Cuenta y Uso Aceptable",
                body = "Nos reservamos el derecho de suspender o bloquear el acceso en caso de abuso tecnico, incluyendo bots, automatizacion no autorizada, manipulacion de clasificaciones o envio masivo de consultas a Firebase Firestore."
            ),
            LegalSection(
                number = "05",
                title = "Eliminacion Permanente de la Cuenta",
                body = "Puedes eliminar permanentemente tu cuenta en cualquier momento desde Perfil -> Ajustes -> Zona de Peligro -> Eliminar cuenta. Esta accion borra de forma irreversible tus datos en la nube, cache local y cuenta de Firebase Authentication. Contacto: kontakt@bravexo.pl."
            )
        ),
        footerContact = "Operador: Bravexo Terminal • kontakt@bravexo.pl"
    )

    else -> LegalDocumentContent(
        type = LegalDocumentType.TERMS_OF_SERVICE,
        badge = "TERMS OF SERVICE • PAPER TRADING",
        title = "Bravexo Terminal Terms of Service",
        versionLabel = "Version $LEGAL_DOCUMENTS_VERSION",
        intro = "By accessing or using Bravexo Terminal, you agree to these Terms of Service. Please read the educational paper-trading disclaimer carefully before continuing.",
        sections = listOf(
            LegalSection(
                number = "01",
                title = "Paper Trading Only — Not Financial Advice",
                body = "Bravexo Terminal is strictly an educational trading simulator (Paper Trading Only). All balances, tokens, stocks, and executed trades inside the app are 100% virtual and carry zero real-world monetary value. Simulated performance does not guarantee future results in live markets. Bravexo Terminal does not provide investment advice, financial recommendations, or brokerage services."
            ),
            LegalSection(
                number = "02",
                title = "Market Data & No Official Affiliation",
                body = "Displayed market quotes for stocks and memecoins are provided for simulation purposes only, without any warranty regarding accuracy, completeness, or zero latency. Bravexo Terminal is an independent application and has no official affiliation, endorsement, or partnership with Pump.fun or TradingView."
            ),
            LegalSection(
                number = "03",
                title = "Features Under Construction",
                body = "Any feature labeled \"Under Construction\", \"Soon\", or \"In Development\" — including Open Live Account and Normal Trading — is inactive and shown strictly as a preview. Real-money trading is not enabled."
            ),
            LegalSection(
                number = "04",
                title = "Account Rules & Technical Abuse Prevention",
                body = "You agree to use Bravexo Terminal fairly. We reserve the right to restrict or suspend access in the event of technical abuse, including automated botting, leaderboard manipulation, or spamming requests to the Firebase Firestore database."
            ),
            LegalSection(
                number = "05",
                title = "Permanent Account Deletion",
                body = "You may permanently delete your account at any time inside the app via Profile -> Settings -> Danger Zone -> Delete Account. Confirming deletion irreversibly erases your cloud profile, synced history, local cache, and Firebase Authentication account. Support: kontakt@bravexo.pl."
            )
        ),
        footerContact = "Operator: Bravexo Terminal • kontakt@bravexo.pl"
    )
}
