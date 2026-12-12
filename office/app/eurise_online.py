#!/usr/bin/env python3
"""Correzioni al sorgente di Collabora Online (kit e comune) per il motore di Eurise Office.

Uso: python3 office/app/eurise_online.py <cartella di online>   (subito dopo il checkout, prima di autogen)

Chiusura del motore trovata il 13 novembre 2026 con la diagnosi (office/app/diag): SIGSEGV nel thread kitbroker in
UnitKit::get(), chiamata da Document::drainQueue() appena creata la sessione. Su mobile nessuno chiama UnitWSD::init
(in COOLWSD::innerInitialize sta dentro «#if !MOBILEAPP»), quindi la tabella dei test di unità resta vuota e
UnitKit::get() legge GlobalArray[-1]. Le altre chiamate del kit sono già protette con «if (!Util::isMobileApp())»;
questa no. Due correzioni:
1. drainQueue salta il filtro dei test su mobile, come fanno le altre chiamate;
2. UnitKit::get() su mobile, se la tabella è vuota, restituisce un UnitKit vuoto (nessun test, tutti i filtri spenti)
   invece di leggere fuori dalla memoria: rete di sicurezza per chiamate simili in versioni future.
Poi (12 dicembre 2026) il livello di sicurezza delle macro su Android, scelto da Office a ogni apertura e passato
al kit con una chiamata JNI (sotto).
Ogni sostituzione deve riuscire: se Collabora cambia quelle righe, lo script si ferma e lo dice.
"""
import sys
from pathlib import Path

online = Path(sys.argv[1]).resolve()


def patch(rel: str, old: str, new: str) -> None:
    f = online / rel
    s = f.read_text()
    if new in s:
        return
    if s.count(old) != 1:
        sys.exit(f"eurise_online: in {rel} non trovo una e una sola volta:\n{old}")
    f.write_text(s.replace(old, new))
    print(f"eurise_online: {rel} corretto")


patch(
    "kit/Kit.cpp",
    "    if (UnitKit::get().filterDrainQueue())\n",
    "    if (!Util::isMobileApp() && UnitKit::get().filterDrainQueue())\n",
)

# Macro nei documenti (decisione del proprietario, 8 dicembre 2026: spente di base, interruttore in Office). Sul motore
# Android LibreOffice ignora EnableMacrosExecution (desktop/source/lib/init.cxx: MacroExecMode::USE_CONFIG) e a ogni
# apertura fissa il livello di sicurezza delle macro con il MacroSecurityLevel delle opzioni (SetMacroSecurityLevel);
# COOLWSD mette 1, «medio»: chiede e, con un sì, le fa partire. Sul telefono il livello lo sceglie Office, documento per
# documento: il guscio (EuriseSuite.macroPolicy) lo passa al kit con una chiamata JNI prima di ogni apertura, 1 solo se
# l'interruttore è acceso; in ogni altro caso 3, «molto alto»: partono solo le macro dei percorsi fidati (SecureURL, vuoto
# sul motore), firmate o no, senza avviso (sfx2 adjustMacroMode, FROM_LIST_NO_WARN).
# Chiamata JNI e non variabile d'ambiente: sull'emulatore (librerie arm64 tradotte) l'ambiente scritto da Java con
# Os.setenv non è quello che legge il codice nativo (prova del 12 dicembre: Java scriveva «1», il kit non la vedeva).
patch(
    "kit/Kit.cpp",
    "std::shared_ptr<lok::Document> Document::load(const std::shared_ptr<ChildSession>& session,\n",
    "#ifdef __ANDROID__\n"
    "/// Eurise: livello di sicurezza delle macro per la prossima apertura, scritto da\n"
    "/// LOActivity.euriseMacroLevel (android/lib/src/main/cpp/androidapp.cpp). Di base 3: macro spente.\n"
    "std::atomic<int> euriseMacroSecurityLevel{3};\n"
    "#endif\n\n"
    "std::shared_ptr<lok::Document> Document::load(const std::shared_ptr<ChildSession>& session,\n",
)
patch(
    "kit/Kit.cpp",
    "    if (!macroSecurityLevel.empty())\n"
    "        options += \",MacroSecurityLevel=\" + macroSecurityLevel;\n",
    "#ifdef __ANDROID__\n"
    "    {\n"
    "        // Eurise: il livello lo sceglie Office (EuriseSuite.macroPolicy); senza scelta, macro spente (3).\n"
    "        (void)macroSecurityLevel;\n"
    "        const bool euriseAsk = euriseMacroSecurityLevel.load() == 1;\n"
    "        options += euriseAsk ? \",MacroSecurityLevel=1\" : \",MacroSecurityLevel=3\";\n"
    "        LOG_INF(\"Eurise: MacroSecurityLevel=\" << (euriseAsk ? 1 : 3));\n"
    "    }\n"
    "#else\n"
    "    if (!macroSecurityLevel.empty())\n"
    "        options += \",MacroSecurityLevel=\" + macroSecurityLevel;\n"
    "#endif\n",
)
patch(
    "android/lib/src/main/cpp/androidapp.cpp",
    "/// Create the COOLWSD instance.\n",
    "/// Eurise: il livello di sicurezza delle macro per il prossimo documento (EuriseSuite.macroPolicy): 1 = il motore\n"
    "/// chiede prima di farle partire, ogni altro valore = 3, spente. Lo legge Document::load (kit/Kit.cpp).\n"
    "extern std::atomic<int> euriseMacroSecurityLevel;\n"
    "extern \"C\" JNIEXPORT void JNICALL\n"
    "Java_org_libreoffice_androidlib_LOActivity_euriseMacroLevel(JNIEnv*, jobject, jint level)\n"
    "{\n"
    "    euriseMacroSecurityLevel.store(level == 1 ? 1 : 3);\n"
    "    LOG_INF(\"Eurise: livello delle macro per il prossimo documento \" << (level == 1 ? 1 : 3));\n"
    "}\n\n"
    "/// Create the COOLWSD instance.\n",
)

patch(
    "common/Unit.cpp",
    "UnitKit& UnitKit::get()\n{\n    assert(GlobalArray[GlobalIndex]);\n",
    "UnitKit& UnitKit::get()\n{\n"
    "    if constexpr (Util::isMobileApp())\n"
    "    {\n"
    "        // Eurise: su mobile UnitBase::init non viene chiamata, la tabella dei test può essere vuota.\n"
    "        if (GlobalArray == nullptr || GlobalIndex < 0 || GlobalArray[GlobalIndex] == nullptr)\n"
    "        {\n"
    "            static UnitKit noTests(\"UnitKit\");\n"
    "            return noTests;\n"
    "        }\n"
    "    }\n"
    "    assert(GlobalArray[GlobalIndex]);\n",
)
