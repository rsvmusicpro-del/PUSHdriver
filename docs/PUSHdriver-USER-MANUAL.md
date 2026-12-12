# PUSHdriver — Manuel d’utilisation
## Ableton Push 1 avec Bitwig Studio

**Branche décrite :** `custom`  
**Base logicielle :** DrivenByMoss 19.2.2 · Bitwig Extension API 17 · Java 17  
**Matériel visé :** Ableton Push 1 d’origine, en USB-MIDI.

Ce manuel décrit les fonctions présentes dans le code de la branche `custom`. PUSHdriver reprend les modes, vues, commandes et mappings de DrivenByMoss, avec des adaptations spécifiques au Push 1 et à Bitwig. Une fonction héritée du framework n’est pas nécessairement une nouveauté de PUSHdriver.

> **Périmètre :** ce document décrit le code effectivement intégré à `custom`. Dans le mode Device, In/Out participe à la navigation contextuelle définie par les commandes PUSHdriver ; les flèches assurent la navigation horizontale/verticale standard. Les changements proposés dans des pull requests non fusionnées ne font pas partie du build de référence.

---

## 1. Installation et démarrage

### Compatibilité
- Ableton Push 1. Le Push 2 et son écran USB/HID ne sont pas pris en charge par ce paquet.
- Bitwig Studio 4.3.10 · Extension API 17.
- Extension compilée avec Java 17.
- Ports MIDI Push 1 accessibles à Bitwig.

### Installer
1. Récupérer le fichier `PUSHdriver.bwextension` fourni avec le build.
2. Copier le fichier dans le dossier **Extensions** de Bitwig Studio (créer ce dossier s’il n’existe pas).
3. Redémarrer Bitwig Studio ou actualiser la liste des extensions si la version de Bitwig le permet.
4. Dans les paramètres de contrôleurs de Bitwig, ajouter PUSHdriver / Ableton Push et choisir les ports MIDI d’entrée et de sortie correspondant au Push 1.
5. Vérifier les réactions des pads, boutons, LED et LCD.

Le nom du port MIDI dépend du système et du pilote. Le simulateur logiciel du dépôt ne crée pas de port MIDI système et ne peut pas être choisi comme contrôleur dans une autre application.

### Première vérification
- Appuyer sur un bouton : le retour LED doit suivre l’état du contrôleur.
- Tourner un encodeur dans un mode qui l’utilise : une valeur doit évoluer.
- Vérifier l’affichage LCD.
- En cas d’absence de détection, vérifier ports MIDI, câble USB, permissions MIDI et journal Bitwig.

---

## 2. Repères physiques

| Élément | Fonction générale |
|---|---|
| Grille 8 × 8 | 64 pads sensibles à la vélocité et à la pression ; fonction déterminée par la vue active |
| Rangée supérieure (8 boutons) | Sélection/navigation contextuelle : filtres Browser, appareils ou pages de paramètres |
| Rangée inférieure (8 boutons) | Actions contextuelles : filtres suivants, états d’appareils, hiérarchie |
| 9 encodeurs principaux | Réglage des paramètres de la vue ou du mode actif |
| 2 petits encodeurs | Fonctions contextuelles héritées du contrôleur Push |
| Touches des encodeurs | Sélection de colonne, contrôle tactile ou geste contextuel selon le mode |
| Quatre flèches | Navigation horizontale et verticale |
| Shift | Modifie plusieurs gestes, notamment la navigation par pages |
| In / Out | Navigation contextuelle Device / Browser et pages de paramètres |
| Touch Strip | Ruban tactile et pitch bend selon la vue/le mode |
| LCD | Quatre lignes de 68 caractères logiques |
| Transport | Lecture/arrêt, enregistrement et métronome selon le contexte |
| Footswitch 1 et 2 | Entrées pédales ; Footswitch 2 utilise par défaut l’action Sustain Pedal dans la configuration testée |

Les boutons sont momentanés : appui = valeur MIDI 127, relâchement = 0. Les encodeurs transmettent des déplacements relatifs. Le ruban utilise le pitch bend et un événement tactile.

---

## 3. Navigation générale

### Flèches
- **← / → sans Shift** : élément précédent/suivant dans le mode actif (piste, appareil, élément de liste ou page de séquence selon le contexte).
- **Shift + ← / →** : page précédente/suivante d’éléments dans le mode actif.
- **↑ / ↓ sans Shift** : scène précédente/suivante.
- **Shift + ↑ / ↓** : page précédente/suivante de scènes.
- Dans **Scene Play**, la banque de scènes est de 64 scènes ; Shift change de banque de 64.
- Les flèches naviguent ; elles ne lancent pas de clip ou de scène.

Les LED des flèches indiquent si le déplacement demandé est disponible. Avec Shift, elles reflètent la disponibilité d’une page entière.

### In / Out sur `custom`
- **In** : progression vers l’élément, la colonne ou la page suivante.
- **Out** : retour vers l’élément, la colonne ou la page précédente.
- En **Device**, In sélectionne l’appareil suivant et Out l’appareil précédent lorsque la liste d’appareils est affichée ; lorsque les paramètres sont affichés, In passe à la page suivante et Out à la page précédente.
- En **Browser**, In (CC 62) déplace la fenêtre de sept colonnes de filtres vers la droite et Out (CC 63) vers la gauche, sans changer le type de contenu. Les boutons de rangée et les encodeurs sélectionnent les colonnes visibles et parcourent leurs éléments.
- En **Device Chains**, In/Out reste inactif : l’API 17 ne fournit pas de curseur de chaîne sélectionnée suffisamment fiable pour une navigation précédente/suivante sûre.
- En **Session**, les commandes de pages de banque de pistes conservent leur comportement établi.
- Dans les vues **Sequencer**, les commandes sont transmises à la navigation de page de la vue.

> Le comportement In/Out ci-dessus décrit la branche `custom`. Les changements d’une pull request ne font partie du build de référence qu’après leur fusion.

---

## 4. Session et gestion des clips

La vue Session présente les pistes et emplacements de clips sous forme de grille.

### Clips
- Un pad correspondant à un emplacement lance le clip de cet emplacement.
- **Duplicate + pad** : copie le clip source vers l’emplacement cible.
- **Delete + pad** : supprime le clip ciblé.
- **Stop + pad** : arrête la lecture de la piste correspondante.
- **Shift + Stop** : arrête tous les clips.
- Les banques Session sont organisées en groupes de pistes et de scènes ; la navigation par pages permet de parcourir les banques.

### Fixed Length (bouton FIXED LENGTH)
Le mode Fixed Length sépare la durée temporaire de création du réglage par défaut :
- **Rangée supérieure (ROW1)** : choisit la durée du prochain clip créé, temporairement, parmi 1, 2, 4, 8, 16, 32, 64 ou 128 temps en 4/4.
- **Rangée inférieure (ROW2)** : choisit la longueur de clip par défaut persistante.
- Utiliser ROW1 ne modifie pas le réglage persistant de ROW2.

### Mode Clip (bouton CLIP)
Le mode Clip édite le clip courant lorsqu'il existe :
- Encodeurs 1 et 2 : début et fin de la plage de lecture.
- Encodeurs 3 et 4 : début et longueur de boucle.
- Encodeur 5 : activer/désactiver la boucle.
- Encodeur 7 : activer/désactiver le shuffle.
- Encodeur 8 : régler l'accent ; **Delete + toucher de l'encodeur 8** réinitialise l'accent.
- **Shift + encodeur** : réglage fin des paramètres de plage/boucle/accent.
- Rangée inférieure, bouton 1 : épingler/désépingler un clip de notes lorsque Bitwig expose la capacité de pinning.
- Rangée inférieure, bouton 8 : ouvrir la sélection de couleur du clip.
- Appuyer à nouveau sur **CLIP** quitte le mode.

Les boutons dédiés **DOUBLE** et **QUANTIZE** restent disponibles hors du mode Clip :
- **DOUBLE** : double le contenu du clip de notes sélectionné.
- **QUANTIZE** : quantifie les notes du clip sélectionné selon le pourcentage de quantification configuré.

Les réglages de plage, boucle et accent sont transmis au modèle de clip Bitwig ; PUSHdriver ne simule pas les fonctions de clip propres à Ableton Live qui ne sont pas exposées par l'API 17.

### Édition de notes dans l’Arrangement (Push 1)
1. Dans Bitwig, sélectionnez un clip MIDI dans la timeline **Arranger**.
2. Appuyez sur **Shift + CLIP** sur le Push 1 : les vues Sequencer, Poly Sequencer, Drum, Drum 4, Drum 8 et Raindrops ciblent alors le curseur du clip Arrangement sélectionné.
3. Utilisez les pads comme d’habitude pour ajouter, modifier ou supprimer les notes.
4. Appuyez à nouveau sur **Shift + CLIP** pour revenir au curseur de clip **Launcher/Session**.

Si aucun clip de notes n’est sélectionné dans l’Arranger, PUSHdriver refuse le changement de contexte. Le mode Session/Launcher reste le mode par défaut. Cette fonction édite le contenu musical du clip sélectionné ; elle ne permet pas de créer, déplacer, rogner, scinder ou supprimer les blocs de clips sur la timeline.

Ce contexte d’édition ne désactive pas les fonctions globales de composition et de mixage : le transport, le mixeur des pistes, le mode Master, les appareils, l’écriture d’automation de l’Arrangement et Note Repeat restent accessibles par leurs commandes habituelles. Note Repeat traite les notes jouées en direct sur l’entrée MIDI ; pour enregistrer ces répétitions dans l’Arrangement, armez la piste et lancez l’enregistrement Bitwig. Il ne réécrit pas les notes déjà présentes dans le clip sélectionné.


La couverture runtime vérifie une banque virtuelle de huit pistes × huit emplacements et une banque de 64 scènes. Le lancement réel, la quantification, les transitions et le moteur audio restent ceux de Bitwig Studio.

### Scènes
- Les flèches verticales parcourent les scènes.
- Shift + flèche verticale change de page de scènes.
- Scene Play conserve sa banque de 64 scènes.
- Les flèches servent à naviguer et ne déclenchent pas une scène par accident.

---

## 5. Pistes, mixage et transport

### Contrôle des pistes
Le modèle testé expose huit pistes indépendantes. Selon le mode actif, les encodeurs principaux pilotent notamment :
- **Volume** : niveau de chaque piste.
- **Pan** : panoramique de chaque piste.
- **Send 1** : premier départ auxiliaire de chaque piste.
- **Mute** : état muet de la piste via la commande dédiée.

Le runtime virtuel vérifie les huit encodeurs de piste, les déplacements relatifs positifs/négatifs, le toucher d’encodeur et la remise à zéro d’un paramètre par **Delete + toucher de l’encodeur** dans les scénarios couverts.

### Transport
Les commandes héritées du Push pilotent lecture/arrêt et enregistrement selon les affectations du contrôleur. Le métronome peut être activé/désactivé ; **Shift + Metronome** bascule le clic/tick dans le scénario couvert par les tests.

Le comportement précis dépend de l’état du transport et des fonctions exposées par Bitwig.

### Automation
- **Automation** bascule l’écriture d’automation de l’Arrangement dans Bitwig.
- **Shift + Automation** bascule séparément l’écriture d’automation du Clip Launcher.
- **Delete + Automation** réinitialise les overrides d’automation.
- Un appui long sur **Automation** ouvre temporairement le choix du mode d’écriture ; relâcher le bouton restaure le mode précédent.
- **Select + Automation** parcourt les modes d’écriture lorsque cette commande est disponible dans le mapping actif.

Ces commandes pilotent le transport Bitwig et restent indépendantes du contexte d’édition de notes activé par **Shift + CLIP**. Le banc virtuel vérifie le routage des commandes et leur coexistence avec l’édition Arrangement ; seul Bitwig en direct peut confirmer l’enregistrement effectif des courbes et leur comportement temporel.

### Mode Master (bouton MASTER)
Le bouton **MASTER** ouvre le mode de la piste Master. Les quatre premiers encodeurs contrôlent :
- Encodeur 1 : volume Master.
- Encodeur 2 : panoramique Master.
- Encodeur 3 : volume Cue, si la capacité Bitwig **CUE_VOLUME** est disponible.
- Encodeur 4 : mix Cue, si **CUE_VOLUME** est disponible.

Le toucher des encodeurs transmet l'état d'automation à Bitwig ; **Delete + toucher** réinitialise le paramètre correspondant. La rangée supérieure permet :
- Bouton 1 avec **Record** maintenu : armer/désarmer la piste Master.
- Bouton 5 : activer/désactiver le moteur audio du projet.
- Boutons 7 et 8 : projet précédent/suivant.

La rangée inférieure :
- Bouton 1 : bascule l'état Mute ou Solo selon le réglage de mode du contrôleur.
- Bouton 7 : charger un projet.
- Bouton 8 : enregistrer le projet.

Les boutons Load/Save utilisent les opérations de projet de l'API Bitwig ; l'ouverture effective des dialogues et la sauvegarde du projet sont à qualifier dans une session Bitwig réelle. Les fonctions propres à la section Master d'Ableton Live ne sont pas présentées comme disponibles si Bitwig ne fournit pas d'équivalent.

### Pédales
- Footswitch 1 (CC 64) est accepté comme entrée MIDI brute de sustain par le filtre B040?? de l’entrée Push; il n’est pas routé via la commande Footswitch configurable.
- Footswitch 2 (CC 69) est relié à la commande Footswitch configurable; son réglage par défaut est Sustain Pedal et émet CC64 à l’appui et au relâchement.
- Ainsi, les deux entrées peuvent déclencher Sustain par défaut, mais par deux chemins distincts.
- Les affectations peuvent dépendre de la configuration Bitwig et du profil de contrôleur chargé.

---

## 6. Mode Device : appareils et paramètres

Le mode Device permet de parcourir les appareils de la piste ou du contexte sélectionné, puis de modifier leurs paramètres.

### Liste d’appareils
- La rangée supérieure représente les appareils disponibles dans la banque visible.
- Le bouton correspondant sélectionne l’appareil.
- **In / Out** et les flèches horizontales naviguent entre les appareils sur `custom`.
- **Shift + ← / →** change de page d’appareils.
- Un appareil absent ou un emplacement vide est signalé comme indisponible.

### Pages de paramètres
- Le bouton de la rangée supérieure correspondant à une page sélectionne cette page.
- **In / Out** passe à la page précédente/suivante.
- Les encodeurs principaux règlent les paramètres affichés.
- Les pages vides ne sont pas présentées comme sélectionnables.

### Rangée inférieure : commandes d’appareil
Selon les capacités exposées par Bitwig et l’appareil sélectionné, les huit boutons inférieurs correspondent à :
1. **On** : activer/désactiver l’appareil.
2. **Parameter section** : afficher/masquer une section de paramètres si l’hôte le prend en charge.
3. **Expanded** : développer/réduire l’affichage de l’appareil.
4. **Chains** : ouvrir/fermer la vue des chaînes si les chaînes de slots sont prises en charge.
5. **Devices / Parameters** : basculer entre liste d’appareils et pages de paramètres.
6. **Pin** : épingler/désépingler l’appareil si l’hôte prend cette fonction en charge.
7. **Window** : ouvrir/fermer la fenêtre de l’appareil.
8. **Up** : demander le retour vers l’objet parent. La destination et la disponibilité dépendent du contexte et des capacités exposées par Bitwig ; ce chemin n’est pas validé de bout en bout pour tous les appareils.

Les fonctions indisponibles dans l’API ou pour l’objet courant sont désactivées et signalées par une LED grise. Ce n’est pas nécessairement un défaut du contrôleur.

### Couleurs de navigation
- **Vert** : sélection ; vif pour l’élément sélectionné, atténué pour les éléments disponibles.
- **Bleu** : navigation et contexte.
- **Ambre/orange** : état et actions.
- **Orchidée/violet** : hiérarchie, notamment Chains et Up.
- **Gris atténué** : commande indisponible ou emplacement vide.

Les couleurs sont les indices de palette natifs du Push 1, pas des valeurs RGB destinées à l’écran du Push 2.

---

## 7. Device Chains

La vue Chains affiche les chaînes de slots exposées par l’appareil sélectionné.
- Le bouton **Chains** ouvre ou ferme cette vue lorsque l’appareil expose des chaînes de slots.
- La rangée supérieure permet de sélectionner un slot de chaîne disponible ; la sélection revient ensuite au mode Device parameters.
- La sélection d’un slot place le curseur API 17 sur le premier appareil de ce slot. Une fois revenu en mode Device, les flèches gauche/droite parcourent la banque des appareils frères de ce slot ; elles ne pilotent pas la navigation In/Out pendant que la vue Chains est active.
- **Up** peut demander le retour vers l’appareil ou l’objet parent, mais sa destination dépend du contexte hôte et n’est pas validée de bout en bout.
- In/Out reste inactif dans Chains afin d’éviter de déplacer une sélection ambiguë.

La présence et la profondeur des chaînes dépendent de l’appareil Bitwig sélectionné.

---

## 8. Browser : recherche et sélection

Le Browser utilise les rangées de boutons, les encodeurs et les flèches pour parcourir catégories, filtres et résultats.

### Colonnes de filtres
- Les colonnes visibles sont présentées sur les boutons de rangée.
- **In / Out** : colonne de filtre suivante/précédente.
- **Bouton supérieur d’une colonne** : élément précédent dans cette colonne.
- **Bouton inférieur d’une colonne** : élément suivant dans cette colonne.
- **Toucher un encodeur** : sélectionne la colonne correspondante.
- **Tourner l’encodeur touché** : change l’élément du filtre sélectionné.
- Un seul encodeur est traité comme colonne active à la fois.
- **Delete + toucher l’encodeur** : réinitialise le filtre de cette colonne lorsqu’elle existe.

### Résultats et préécoute
- Le huitième couple de boutons de rangée est dédié à la navigation dans les résultats.
- Toucher le huitième encodeur sélectionne la colonne des résultats ; tourner cet encodeur déplace la sélection.
- L’écran indique le type de contenu, les filtres, les informations et le résultat sélectionné.
- Les limites de début/fin sont respectées ; les LED indiquent les directions disponibles.
- **Shift + ← / →** : type de contenu Browser précédent/suivant.
- **Shift + bouton supérieur de la huitième colonne** : bascule la préécoute lorsque l’hôte expose cette fonction.
- La préécoute est affichée à l’écran lorsqu’elle est prise en charge.

En quittant le Browser, le mode arrête la navigation Browser côté hôte.

---

## 9. Notes, clavier et Drum

Les vues Note et Drum sont les vues de jeu du Push. La grille transmet les notes au contexte actif ; les touches peuvent être organisées selon la gamme, l’octave et le périphérique sélectionné.

### Vue Note
- Les 64 pads jouent les notes correspondant au mapping de la vue.
- La vélocité du pad est transmise à la note.
- La pression/aftertouch est transmise tant que le pad est maintenu.
- Les changements de gamme et d’octave modifient la correspondance des pads sans modifier les notes déjà enregistrées dans un clip.

### Vue Chords 2
- Chords 2 reprend les mêmes qualités d’accords que Chords, mais place toujours la fondamentale jouée au-dessus des notes d’accompagnement : elle monte d’une octave dans la zone normale, puis les notes d’accord descendent d’une octave dans l’extrême aigu pour rester dans la plage MIDI 0–127. Les pads hors grille, les notes non mappées et les pistes qui ne reçoivent pas de notes sont ignorés.
- Les notes complémentaires restent calculées à partir de la fondamentale d’origine ; dans l’extrême aigu, leur base est abaissée d’une octave pour garder la fondamentale jouée au sommet de l’accord.
- La vue conserve les qualités d’accord et le comportement de gamme fournis par DrivenByMoss.

### Vues Drum : rôles distincts, pas de doublons

Le menu **Note View Select** sépare les vues de séquence (rangée supérieure) des vues de jeu (rangée inférieure). Les intitulés Drum sont proches, mais les vues ne font pas la même chose :

- **Drum** (rangée supérieure) : vue hybride en trois zones : bas-gauche 4 × 4 pour jouer les 16 premiers sons, bas-droite 4 × 4 pour choisir la longueur de boucle/mesure, et haut 8 × 4 pour programmer jusqu’à 32 pas.
- **Drum 4** (rangée supérieure) : séquenceur dédié à quatre lanes, réparties sur les deux moitiés de la grille.
- **Drum 8** (rangée supérieure) : séquenceur dédié à huit lanes.
- **Drum64** (rangée inférieure) : vue de jeu des 64 pads, organisée en blocs 4 × 4 ; elle sert à sélectionner et jouer les pads, pas à programmer les pas comme Drum 4/8.
  Les commandes d’octave parcourent les banques par blocs de 16 pads ; la plage de notes affichée sur l’écran suit exactement le décalage MIDI de la banque active.
- **Raindrops** (rangée supérieure) : vue alternative générative ; elle accepte les notes Push 1 dans la plage MIDI 36–99 et les vélocités 1–127 avant d'écrire la séquence correspondante dans le clip.

Les banques, couleurs et états de pads dépendent du périphérique et des informations réellement exposées par Bitwig. Les tests virtuels vérifient les adresses et mappings logiciels ; le comportement audio et les banques de pads réelles restent à qualifier dans Bitwig.

### Scénarios de la matrice 8 × 8
- **Jouer et enregistrer rapidement** : choisir Drum pour auditionner les sons dans le quart bas-gauche, régler la boucle dans le quart bas-droit et saisir un motif de 32 pas dans les quatre rangées supérieures.
- **Programmer quatre sons sur une mesure longue** : choisir Drum 4 ; les quatre lanes occupent les deux moitiés de la grille et les colonnes couvrent 16 pas.
- **Programmer huit sons sur une mesure courte** : choisir Drum 8 ; chaque rangée représente une lane et chaque colonne un pas, soit 8 × 8.
- **Jouer un kit étendu** : choisir Drum64 ; les 64 pads sont jouables, organisés en quatre blocs 4 × 4. Les boutons d’octave parcourent les banques par pas de 16 notes.
- **Éditer le groove** : utiliser Repeat et Accent pendant le jeu ou la saisie ; les états de note, sélection, lecture, enregistrement et mute sont reflétés par les couleurs disponibles du Push 1 et celles exposées par le périphérique.


Les sons et la réponse audio sont gérés par Bitwig et les plug-ins chargés.

---

## 10. Séquenceur pas à pas

### Note Repeat et Fill Mode
- **Repeat** active/désactive la répétition de notes lorsque le service correspondant est exposé par Bitwig.
- **Select + Repeat** active/désactive le Fill Mode du transport ; ce raccourci ne doit pas activer/désactiver Note Repeat.
- **Shift + Repeat** ou un appui long sur Repeat ouvre temporairement le mode de réglage Note Repeat.
- Dans ce mode, les deux premiers boutons supérieurs règlent la période, les deux suivants la longueur de note (si prise en charge), puis les boutons suivants contrôlent latch, vélocité par pression, synchronisation/free-running et shuffle selon les capacités de l'hôte.
- Les encodeurs règlent la période, la longueur, le mode d'arpégiateur, les octaves et la quantité de shuffle lorsque ces paramètres sont disponibles.
- Les réglages non exposés par Bitwig restent indisponibles ; le logiciel ne simule pas un moteur de répétition absent.

Le service Note Repeat peut être fourni par Bitwig après le démarrage du contrôleur. PUSHdriver résout alors le service courant lors des changements de réglage au lieu de conserver une référence initialement absente.

Note Repeat est un traitement global de l’entrée MIDI et reste utilisable lorsque **Shift + CLIP** cible un clip Arrangement. Il répète les notes jouées en direct ; il ne transforme pas les notes déjà enregistrées du clip en répétitions. Pour capturer le jeu répété dans la timeline, armez la piste et enregistrez avec le transport Bitwig.

Le séquenceur classique programme des notes dans un clip via la grille.
- Les rangées représentent les notes disponibles ; les colonnes représentent les pas.
- Un pad de pas ajoute ou modifie la note correspondante selon l’état du pas.
- **Shift + pad de pas** déclenche le geste de répétition du séquenceur.
- **Select + pad de pas** ouvre l’édition de note lorsque cette combinaison est disponible.
- Un appui long sur un pas permet d’inspecter/éditer la note correspondante.
- Les pages se parcourent avec les flèches horizontales ou les commandes de page de la vue.

### Suivi du playhead
Le séquenceur suit automatiquement la page du playhead pendant la lecture lorsqu’un clip de notes existe.
- Une navigation manuelle gauche/droite désactive le suivi automatique pour éviter que la page ne soit immédiatement remplacée.
- Un appui simple sur un indicateur de page sélectionne cette page ; choisir la page du playhead rétablit le suivi automatique, choisir une autre page la verrouille à l’écran.
- Pour définir une boucle, maintenir deux indicateurs de page, puis relâcher les deux. La boucle est appliquée une seule fois après le dernier relâchement, quel que soit l’ordre de relâchement.
- Un geste ambigu (plus de deux pages maintenues) est ignoré ; quitter la vue réinitialise tout geste incomplet.
- L’absence de clip ou d’état de pas est gérée sans navigation invalide.

La rangée supérieure de pages appartient au séquenceur classique. Le Poly Sequencer utilise ses huit rangées de pads pour le clavier et la programmation des pas ; PUSHdriver ne détourne donc pas ces pads pour une navigation de pages incompatible avec cette disposition.

---

## 11. Poly Sequencer

La vue Poly Sequencer est organisée en deux zones :
- **Quatre rangées inférieures** : clavier de 32 notes, sensible à la gamme et à l’octave.
- **Quatre rangées supérieures** : grille des pas du séquenceur.

### Sélection persistante et programmation multi-note
1. Jouer une note sur un pad inférieur : elle est jouée et ajoutée à la sélection de programmation.
2. Relâcher le pad : la note reste dans la sélection.
3. **Select + pad inférieur** : ajoute ou retire cette note de la sélection sans la jouer.
4. Taper un pas dans la zone supérieure : toutes les notes sélectionnées sont ajoutées à ce pas.
5. Les notes déjà présentes dans ce pas sont conservées ; un tap normal n’efface pas les autres notes.

Si aucune note n’est sélectionnée, l’écran demande d’en sélectionner dans la zone inférieure.

### Éditer un pas existant
- **Appui long sur un pas** : ouvre les notes de ce pas dans la zone inférieure.
- **Pad inférieur normal** pendant cette édition : retire la note correspondante du pas.
- **Select + pad inférieur** pendant cette édition : sélectionne la note individuelle pour modifier sa durée.
- Un autre pas sélectionné ferme l’éditeur du pas précédent.
- Les gestes Shift/Select du séquenceur de base (répétition, édition) sont conservés.

La sélection persistante sert à programmer des accords ou voicings sans maintenir plusieurs pads pendant chaque insertion.

---

## 12. LCD, LED et simulateur

### LCD Push 1
L’écran n’est pas un écran pixel couleur. C’est un ensemble de quatre modules LCD alphanumériques placés côte à côte :
- 4 lignes × 68 caractères logiques.
- 4 modules physiques par ligne, 17 caractères par module.
- 8 cellules logiques par ligne, de largeur alternée 9 et 8 caractères.
- Les caractères spéciaux Push 1 sont transmis comme codes MIDI sept bits.
- Les notifications courtes peuvent occuper le bloc de droite sans écraser les 51 caractères précédents.

Le logiciel conserve les glyphes Push 1 spécifiques. Les dimensions physiques de la dalle, son espacement et sa référence exacte ne sont pas établis par les sources du projet ; aucune dimension en millimètres n’est annoncée.

### Simulateur logiciel
Après assemblage et compilation :
```bash
python3 scripts/test_push1_extension.py --gui
```
Le simulateur expose les 64 pads, vélocité, aftertouch, boutons, Shift, 11 encodeurs et leur toucher, ruban, LED, quatre modules LCD et moniteur MIDI. Il vérifie le comportement logiciel sans matériel physique. Ce n’est pas un port MIDI virtuel du système et il ne se connecte pas à une instance Bitwig séparée.

---

## 13. Dépannage rapide

| Symptôme | Vérification |
|---|---|
| Push 1 non détecté | Câble USB, ports MIDI entrée/sortie dans Bitwig, permissions et journal Bitwig |
| Pads reçus mais aucun retour LED | Port MIDI de sortie et sélection de PUSHdriver |
| LCD vide ou incohérent | Port de sortie et compatibilité Push 1 ; Push 2 non pris en charge |
| Encodeurs sans effet | Mode actif, paramètre affiché et présence d’un appareil/piste sélectionné |
| Bouton grisé | Fonction non exposée par API 17 ou indisponible pour l’objet courant |
| Browser sans résultat | Contenu, filtres et disponibilité du Browser Bitwig |
| Séquenceur qui ne suit plus | Une navigation manuelle peut avoir verrouillé la page ; sélectionner la page du playhead restaure le suivi |
| In/Out inattendu | Vérifier le contexte : Device, paramètres, Browser, Chains, Session ou Sequencer |

---

## 14. Limites et validation

Le build et les tests virtuels prouvent la compilation, la composition du paquet, les valeurs du protocole MIDI couvertes et les scénarios exécutés avec les doubles API 17. Ils ne certifient pas à eux seuls :
- le fonctionnement dans un processus Bitwig Studio 4.3.10 réel ;
- la découverte USB-MIDI sur chaque système ;
- la calibration analogique de vélocité/pression ;
- les délais électriques/USB ou les rebonds des boutons ;
- la luminosité réelle des LED et l’apparence de la vitre LCD ;
- toutes les interactions avec chaque plug-in et chaque projet.

Ces éléments nécessitent une qualification sur un Push 1 physique et dans Bitwig. Le banc virtuel sert à la régression logicielle courante, pas à remplacer les essais matériels.

---

## 15. Références
- [Ableton — Using Push 1](https://www.ableton.com/en/manual/using-push-1/)
- [Push 1 MIDI reference](https://chor.ist/push/midi.html)
- [PUSHdriver — profil matériel et protocole](PUSH1-HARDWARE.md)
- [PUSHdriver — comportement caractérisé](PUSH1-BEHAVIOR.md)
- [PUSHdriver — matrice de couverture virtuelle](VIRTUAL-PUSH1-COVERAGE.md)
- [PUSHdriver — gate de qualité et build local](DEVELOPMENT-QUALITY-GATE.md)
- [Sources DrivenByMoss 19.2.2](../UPSTREAM.md)
