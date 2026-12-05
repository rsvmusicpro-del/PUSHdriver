# MIDImix → PUSHdriver : comparaison fonctionnelle

## Périmètre

Référence : Akai MIDImix utilisé avec Ableton Live 10. Cible : Push 1 original avec Bitwig Studio 4.3.10, Bitwig Extension API 17, Java 17 et DrivenByMoss 19.2.2 épinglé. Cette comparaison porte sur les fonctions, pas sur les messages MIDI bruts : les deux surfaces et protocoles diffèrent.

## Fonctions MIDImix dans Live

Le profil MIDI Mix de Live fournit un contrôle de mixage par banque de huit pistes :

- 8 faders de piste et 1 fader Master.
- 24 potentiomètres, trois rangées de huit : deux rangées de Sends et une rangée de Pan dans le mapping Ableton; le manuel Akai décrit les 24 commandes comme assignables.
- 8 boutons Mute ; maintenir Solo puis presser un Mute transforme l'action en Solo.
- 8 boutons Record Arm.
- Bank Left / Bank Right déplace la fenêtre de huit pistes.
- Send All renvoie les valeurs courantes des contrôles physiques vers le logiciel pour resynchronisation; l'effet dépend du mode pickup/takeover.
- Les commandes peuvent être remappées dans Live avec MIDI Map / Remote.

## Équivalences déjà disponibles dans PUSHdriver

| Fonction | PUSHdriver / Push 1 | Décision |
|---|---|---|
| 8 contrôles simultanés de volume de piste | Mode Volume, huit encodeurs principaux | Disponible |
| Pan de huit pistes | Mode Pan, huit encodeurs principaux | Disponible |
| Send 1 / Send 2 de huit pistes | Modes Send 1 et Send 2, huit encodeurs principaux | Disponible |
| Mute | Rangée de boutons secondaire, couche par défaut Mute | Disponible |
| Solo | Maintenir Solo puis utiliser les boutons Mute | Disponible selon le contrat Push |
| Armement | Commandes Rec Arm du Push | Disponible |
| Banque de pistes | Navigation par pages de huit pistes | Disponible |
| Fader Master | Encodeur/commande Master existant du Push; pas de fader physique | Contrôle disponible, geste différent |
| Trois rangées de 8 potentiomètres | Le Push 1 n'a pas cette matrice de 24 potentiomètres | Non transposable physiquement |
| Send All | Pas de bouton Push 1 équivalent documenté | Ne pas simuler par un renvoi artificiel |
| 8 potentiomètres de contrôle Device | Huit encodeurs principaux en mode Device/Plugin | **Réservés exclusivement aux paramètres du périphérique sélectionné** |

## Décision de conception

Ne pas détourner les huit encodeurs principaux du mode Device/Plugin pour reproduire les rangées Sends/Pan du MIDImix. Les fonctions de mixage MIDImix sont déjà accessibles par les modes Push dédiés : Volume, Pan, Send 1 et Send 2. La sélection des pistes se fait par la banque de huit pistes. Les fonctions Mute, Solo et Arm restent sur leurs boutons Push natifs.

Règles à préserver :

1. En mode Device, les huit encodeurs principaux pilotent les huit Remote Controls/paramètres de la page du périphérique sélectionné.
2. En modes mixer, les mêmes encodeurs pilotent uniquement le paramètre du mode actif (Volume, Pan, Send 1 ou Send 2).
3. La navigation de banque ne doit jamais réaffecter un encodeur à une autre piste/page de manière implicite.
4. Aucun filtrage temporel ou anti-répétition ne doit supprimer des pas d'encodeur légitimes. Les encodeurs Push sont relatifs; chaque message valide est décodé selon le contrat deux-complément, sans debounce arbitraire.
5. Le feedback LED/LCD reste la responsabilité des propriétaires DrivenByMoss existants; aucun second moteur de mixage ou cache DAW ne doit être ajouté.

## Contrats numériques pertinents

- MIDI 7 bits : v ∈ [0,127]; normalisation x = v / 127.
- Encodeurs relatifs Push : Δ(c) = c si 0 ≤ c < 64, sinon Δ(c) = c - 128 pour 64 ≤ c ≤ 127. Le domaine de déplacement physique testé est [-63,63]; 0 signifie aucun mouvement.
- Sensibilité encodeur a ∈ [-100,100] : R(a)=max(0.1,(100+a)/100) si a<0, sinon R(a)=1+9a/100; variation change = Δ(c) × stepSize × R(a).
- Les valeurs normalisées Bitwig et les quantifications des paramètres restent celles de DrivenByMoss/API 17. Ne pas imposer une échelle linéaire 0–127 à un paramètre dont l'hôte expose une autre plage ou quantification.

## Validation attendue

Le banc virtuel doit continuer à vérifier les huit encodeurs principaux dans Device, Volume, Pan, Send 1 et Send 2, y compris les pas positifs/négatifs rapides, les valeurs extrêmes, le toucher, le reset Delete+touch et les transitions de mode/banque. Les tests virtuels API 17 prouvent le contrat contrôleur; ils ne remplacent pas un essai Bitwig 4.3.10 avec Push 1 réel.

## Sources

- Akai, MIDImix User Guide v1.0 : https://cdn.inmusicbrands.com/akai/attachments/MIDIMIX/MIDImix-UserGuide-v1.0.pdf
- Ableton, Live 10 Reference Manual, MIDI and Key Remote Control : https://cdn-resources.ableton.com/resources/67/d8/67d83052-21d3-4528-9b05-d1f34c296e0e/l10manual_en.pdf
- Ableton Live MIDI Mix control-surface implementation reference: https://github.com/gluon/AbletonLive10.1_MIDIRemoteScripts
- Contrats du projet : docs/PROJECT-CONTEXT.md, docs/MATHEMATICAL-MODEL.md, docs/PUSH1-BEHAVIOR.md, docs/ARCHITECTURE-OWNERSHIP.md et docs/DEVELOPMENT-QUALITY-GATE.md.
