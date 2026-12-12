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
Poi (12 dicembre 2026) il livello di sicurezza delle macro su Android, scelto da Office a ogni apertura (sotto).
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
# documento: il guscio (EuriseSuite.macroPolicy) scrive EURISE_MACRO_SECURITY_LEVEL prima di ogni apertura, 1 solo se
# l'interruttore è acceso; in ogni altro caso (variabile assente o diversa) 3, «molto alto»: partono solo le macro dei
# percorsi fidati (SecureURL, vuoto sul motore), firmate o no, senza avviso (sfx2 adjustMacroMode, FROM_LIST_NO_WARN).
patch(
    "kit/Kit.cpp",
    "    if (!macroSecurityLevel.empty())\n"
    "        options += \",MacroSecurityLevel=\" + macroSecurityLevel;\n",
    "#ifdef __ANDROID__\n"
    "    {\n"
    "        // Eurise: il livello lo sceglie Office (EuriseSuite.macroPolicy); senza scelta, macro spente (3).\n"
    "        (void)macroSecurityLevel;\n"
    "        const char* euriseLevel = std::getenv(\"EURISE_MACRO_SECURITY_LEVEL\");\n"
    "        const bool euriseAsk = euriseLevel != nullptr && std::string(euriseLevel) == \"1\";\n"
    "        options += euriseAsk ? \",MacroSecurityLevel=1\" : \",MacroSecurityLevel=3\";\n"
    "        LOG_INF(\"Eurise: MacroSecurityLevel=\" << (euriseAsk ? 1 : 3));\n"
    "    }\n"
    "#else\n"
    "    if (!macroSecurityLevel.empty())\n"
    "        options += \",MacroSecurityLevel=\" + macroSecurityLevel;\n"
    "#endif\n",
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
