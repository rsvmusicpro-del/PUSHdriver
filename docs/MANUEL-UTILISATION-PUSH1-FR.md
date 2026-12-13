# Manuel d’utilisation — PUSHdriver pour Ableton Push 1 et Bitwig Studio

> **Version du manuel :** 1.0 — 13 décembre 2026  
> **Cible documentée :** Ableton Push 1 (première génération), Bitwig Studio 4.3.10, API contrôleur 17, branche de travail PUSHdriver.  
> **Langue :** français.  
>
> Ce manuel décrit le comportement du code et les fonctions héritées de DrivenByMoss intégrées à PUSHdriver. Les intitulés de certains menus peuvent varier légèrement selon la version de Bitwig et la langue de l’application. Les fonctions marquées « Push 1 Expression » sont les ajouts spécifiques de cette branche. Les fonctions standards sont héritées de la surface Ableton Push de DrivenByMoss.

## 1. Présentation et périmètre

PUSHdriver permet d’utiliser le Push 1 comme surface de contrôle de Bitwig Studio : jeu instrumental, lancement de clips, contrôle du transport, mixage, navigation dans les périphériques, édition et séquençage MIDI.

Le Push 1 comporte notamment :

- 64 pads RGB sensibles à la vélocité et à la pression ;
- 11 encodeurs sans fin sensibles au toucher : huit encodeurs principaux, un encodeur Master et deux petits encodeurs ;
- un écran LCD à quatre lignes ;
- un ruban tactile avec indicateurs LED ;
- deux entrées pour pédales ;
- une connexion USB et une alimentation externe.

### Ce que le Push 1 ne fait pas

Le Push 1 n’est pas un Push 3. Il ne possède pas de détection XY/MPE par pad, de processeur autonome, de connexion réseau sans fil, ni de prise en charge MIDI 2.0/UMP dans cette extension. L’expression par pad repose sur la vélocité MIDI et l’aftertouch (pression polyphonique ou canal selon le mode de conversion), pas sur des coordonnées X/Y indépendantes.

### État de validation

La suite de tests virtuelle Linux et macOS Intel de la branche documentée a réussi. Cela vérifie le comportement logiciel simulé et la compilation du paquet. Cela ne remplace pas un essai sur un Push 1 physique. La réponse réelle des pads, l’état mécanique des encodeurs, la lisibilité LCD, la luminosité LED, la polarité des pédales, les pilotes MIDI et le reconnexion USB doivent encore être vérifiés sur le matériel réel.

## 2. Installation et première connexion

### 2.1 Installer l’extension

1. Fermer Bitwig Studio.
2. Récupérer le paquet `.bwextension` construit par le projet (voir la section « Télécharger le paquet » dans le dépôt ou l’artefact de compilation GitHub Actions).
3. Copier le fichier `.bwextension` dans le dossier des extensions Bitwig de l’utilisateur, conformément à la procédure officielle de la version de Bitwig utilisée.
4. Redémarrer Bitwig Studio.
5. Connecter le Push 1 en USB et l’alimenter si nécessaire.

Ne pas installer simultanément plusieurs copies concurrentes de PUSHdriver ou une version de développement et une ancienne version portant le même identifiant : cela rendrait le choix de l’extension ambigu.

### 2.2 Ajouter le contrôleur dans Bitwig

1. Ouvrir **Settings / Préférences**.
2. Aller dans **Controllers / Contrôleurs**.
3. Ajouter un contrôleur, puis choisir la famille **Ableton** et **Push 1** (et non Push 2 ou Push 3).
4. Sélectionner les ports MIDI correspondant au Push 1.
5. Valider et attendre l’initialisation : l’écran et les LED doivent être mis à jour par l’extension.

**Point important — ports du Push 1 :** sur les systèmes où plusieurs ports Push sont présentés, sélectionner le deuxième port MIDI pour l’entrée et la sortie. Sous Windows, il est généralement nommé `MIDIIN2 (Ableton Push)` et `MIDIOUT2 (Ableton Push)`. Les noms peuvent différer sous macOS et Linux. Ne pas appliquer la règle des ports du Push 2/3 au Push 1.

Si le contrôleur n’est pas détecté, vérifier le câble USB, l’alimentation, les ports choisis, puis redémarrer Bitwig. Sous Linux, les permissions USB/udev peuvent nécessiter une configuration système adaptée ; suivre la documentation Bitwig/DrivenByMoss pour la distribution utilisée plutôt que d’exécuter durablement Bitwig en administrateur.

### 2.3 Vérification de base

- Le contrôleur apparaît dans la liste des contrôleurs de Bitwig.
- L’écran LCD reçoit des informations.
- Les LED réagissent au mode actif et à l’état du projet.
- Un pad déclenche une note sur une piste instrument armée et sélectionnée.
- Le bouton Play contrôle le transport.

Si les LED s’allument mais que les pads ne jouent pas, vérifier d’abord la piste sélectionnée, son armement/enregistrement, le périphérique instrument et le port MIDI d’entrée.

## 3. Comprendre les commandes

Les actions ci-dessous décrivent les fonctions Push intégrées dans la surface Bitwig. Certaines combinaisons dépendent du contexte (mode Session, Note, séquenceur, navigateur ou mode d’édition). Une action destructive est signalée explicitement.

### 3.1 Transport et commandes globales

| Commande | Fonction |
|---|---|
| Play | Démarre ou arrête la lecture. Un double appui ramène le curseur au début du morceau. |
| Shift + Play | Active/désactive la répétition (loop). |
| Select + Play | Active/désactive Punch In. |
| Select + Shift + Play | Active/désactive Punch Out. |
| Record | Démarre/arrête l’enregistrement. |
| Shift + Record | Active/désactive l’enregistrement en overdub du Clip Launcher ; dans certains cas arrête l’enregistrement du slot concerné. |
| New | Crée un nouveau clip sur la piste et le slot sélectionnés, lance sa lecture et active l’overdub. |
| Shift + New | Même création sans activer l’overdub du Clip Launcher. |
| Automation | Active/désactive l’écriture d’automation. Un appui long ouvre les réglages de mode d’automation. |
| Shift + Automation | Active/désactive l’écriture d’automation du transport dans le Clip Launcher. |
| Delete + Automation | Réinitialise les overrides d’automation. |
| Fixed Length | Choisit la longueur des nouveaux clips MIDI ; la rangée supérieure permet aussi de créer un clip de la longueur choisie sans mémoriser ce choix. |
| Duplicate | Selon le contexte, duplique une scène, une piste ou un clip. Pour copier un clip en Session : maintenir Duplicate, choisir le clip source, puis le slot de destination vide, et relâcher. |
| Shift + Duplicate | Crée une scène à partir des clips en lecture. |
| Select + Duplicate | Crée une scène à la fin de la liste. |
| Quantize | Quantifie le clip sélectionné selon le réglage de quantification. |
| Shift + Quantize ou appui long | Ouvre les réglages Quantize/Groove. |
| Double / Loop | Duplique le contenu du clip sélectionné (pas le clip lui-même). |
| Undo | Annule la dernière action. |
| Shift + Undo | Rétablit l’action annulée (Redo). |
| Delete | Fonction de suppression contextuelle ; maintenir Delete et utiliser une autre commande pour supprimer l’élément correspondant. |
| Metronome | Active/désactive le métronome. Appui long : réglages du volume et du précompte. |
| Shift + Metronome | Active/désactive les clics du métronome. |
| Tap Tempo | Définit le tempo par frappes successives. |
| Accent | En mode Play et séquenceur, force la vélocité à la valeur d’accent fixe lorsque cette fonction est active. Appui long : réglage de cette valeur. |
| Scale | Active/désactive le mode de gamme. |

### 3.2 Encodeurs

- Les huit encodeurs principaux contrôlent les paramètres affichés dans le mode courant.
- **Shift + encodeur** effectue un réglage fin lorsque le mode le permet.
- **Delete + toucher d’un encodeur** réinitialise le paramètre concerné à sa valeur par défaut dans les modes compatibles.
- Le toucher des encodeurs est utilisé par l’extension pour identifier le paramètre manipulé et certaines fonctions contextuelles.
- Les encodeurs sont relatifs : tourner dans un sens ou l’autre produit des incréments, sans saut imposé à une position absolue.

Sur le Push 1, le neuvième encodeur (Master) contrôle le volume Master ; **Select + Master** contrôle le zoom de l’arrangement.

### 3.3 Commandes spécifiques Push 1

| Commande | Fonction |
|---|---|
| Add Effect | Ajoute un périphérique après le périphérique sélectionné. |
| Shift + Add Effect | Ajoute un périphérique avant le périphérique sélectionné. |
| Select + Add Effect | Ouvre les favoris sur la page Device. |
| Shift + User | Ouvre les réglages matériels Push 1 disponibles, comme la sensibilité des pads. |
| Mute | Sélectionne l’état Mute de la deuxième rangée de boutons. |
| Solo | Sélectionne l’état Solo de la deuxième rangée. |
| Stop Clip | Sélectionne l’état Stop Clip de la deuxième rangée. Dans Bitwig, Shift + bouton de cette rangée exécute l’action alternative correspondante. |
| Select + Stop Clip | Arrête tous les clips en lecture. |
| Shift + Select + Stop Clip | Exécute la fonction alternative d’arrêt global des clips dans Bitwig. |
| Select + Mute | Désactive tous les mutes. |
| Select + Solo | Désactive tous les solos. |
| Petit encodeur 1 | Modifie le tempo ; Shift affine le réglage. Select + rotation modifie le début de la boucle d’arrangement ; Select + Shift affine le réglage. |
| Petit encodeur 2 | Déplace le curseur de lecture ; Shift affine le déplacement. Select + rotation modifie la longueur de la boucle d’arrangement ; Select + Shift affine le réglage. |
| Encodeur Master (9) | Volume Master. Select + rotation : zoom de l’arrangement. |

Les deux petits encodeurs et l’encodeur Master sont distincts des huit encodeurs de paramètres. L’accélération logicielle Push 1 décrite plus loin concerne les onze encodeurs.

## 4. Modes de mixage et de périphériques

### 4.1 Volume

Appuyer sur **Volume**.

- Les huit encodeurs règlent le volume des huit pistes affichées.
- Shift + encodeur : réglage fin.
- La première rangée sélectionne les pistes ; selon la configuration de navigation, elle peut entrer dans un groupe.
- La deuxième rangée agit sur Mute ou Solo selon le bouton de mode choisi.
- Les flèches gauche/droite changent de page de pistes.
- Shift + flèche gauche/droite déplace la piste sélectionnée.
- Maintenir Record puis choisir un bouton de piste pour armer cette piste.
- Delete + bouton de piste supprime la piste : action destructive.

Appuyer une seconde fois sur Volume permet d’accéder au mode Crossfader.

### 4.2 Crossfader

- Les huit encodeurs règlent l’affectation du crossfader pour les huit pistes affichées.
- Les rangées de boutons conservent le comportement de sélection de pistes et de Mute/Solo.
- Ce mode est distinct du mode Volume.

### 4.3 Pan & Send

Appuyer sur **Pan & Send** pour entrer, puis appuyer de nouveau pour parcourir les modes Pan et Send disponibles.

- Les huit encodeurs règlent le panoramique ou les départs Send de la piste ou des pistes concernées.
- Shift + encodeur : réglage fin.
- Les pages de départs permettent de naviguer entre les bus disponibles.
- Pour activer/désactiver un départ lorsque cette fonction est proposée : maintenir Shift, ajouter Select, puis toucher l’encodeur du départ concerné.
- Les boutons de pistes gardent leur fonction de sélection.

### 4.4 Track

Appuyer sur **Track**. Un nouvel appui permet de basculer entre pistes normales et pistes d’effets lorsque le contexte le permet.

Les encodeurs donnent accès aux paramètres de la piste sélectionnée : volume, panoramique, crossfader et départs disponibles. Shift affine le réglage.

### 4.5 Détails de piste

Dans un mode de piste, appuyer puis relâcher **Select** pour entrer dans les détails de piste. Selon les capacités exposées par Bitwig, cette page permet de modifier l’activation, le solo, le mute, l’armement d’enregistrement, le monitoring et la couleur. Si un layer est sélectionné, une page comparable permet de modifier ses états. Le canal MIDI d’insertion/édition des notes peut également être configuré ici.

### 4.6 Device

Appuyer sur **Device**.

- La première rangée sélectionne les périphériques, les chaînes/couches ou les banques selon le niveau de navigation.
- Les huit encodeurs modifient les huit paramètres affichés.
- Shift + encodeur : réglage fin.
- Delete + toucher d’un encodeur : réinitialisation du paramètre.
- Les boutons de la deuxième rangée donnent accès aux fonctions de périphérique : activer/désactiver, afficher/masquer les contrôles distants, changer l’affichage compact/étendu, entrer dans les chaînes compatibles, changer de type de navigation, épingler le périphérique, ouvrir/fermer sa fenêtre et remonter au mode Track.
- Les flèches changent de périphérique ou de page de paramètres selon le contexte.
- Shift + flèches déplace le périphérique sélectionné.
- Mute + Device bascule l’activation du périphérique.
- Browse ouvre la sélection de preset du périphérique.
- Sur Push 1, Select combiné à Volume, Pan & Send ou Track donne accès aux modes de couche correspondants.

### 4.7 Browse

Appuyer sur **Browse** pour ouvrir le navigateur de presets du périphérique sélectionné ou, si aucun périphérique n’est sélectionné, le navigateur d’ajout de périphérique.

- Encodeurs 1 à 7 : filtres disponibles.
- Encodeur 8 : choix du résultat/preset.
- Petit encodeur de tempo : modifie la valeur de la dernière colonne sélectionnée.
- Shift : accélère le défilement dans le mode de preset.
- Première rangée : sélection précédente du filtre ou du résultat.
- Deuxième rangée : sélection suivante.
- Shift + huitième bouton de la première rangée : active/désactive l’aperçu lorsque disponible.
- Flèches gauche/droite : change d’onglet du navigateur.
- Delete + toucher d’un encodeur : réinitialise le filtre concerné.
- Browse confirme la sélection ; Shift + Browse annule.

### 4.8 Master

Appuyer sur **Master**.

Les encodeurs donnent accès aux paramètres Master disponibles, notamment volume, panoramique, volume Cue et mix Cue selon la configuration. Les commandes de la page permettent aussi de basculer l’état du moteur audio et de naviguer entre les projets ouverts lorsque Bitwig expose ces fonctions.

### 4.9 User

Appuyer sur **User** pour accéder aux paramètres de projet et de piste exposés par la page utilisateur.

- Les huit encodeurs modifient les paramètres mappés.
- Shift + encodeur : réglage fin.
- Les flèches gauche/droite changent de page.
- La première rangée sélectionne les pages de paramètres.
- Les deux premiers boutons de la deuxième rangée basculent entre paramètres du projet et paramètres de la piste sélectionnée.

## 5. Modes de jeu sur les pads

Le bouton **Note** ouvre la sélection des vues de jeu et de séquençage. Les pads envoient les notes de l’instrument de la piste sélectionnée, sauf dans les vues où ils servent à éditer des clips ou des notes.

### 5.1 Play

La vue Play répartit les notes de la gamme sur la grille 8×8. Les rangées ont un décalage défini par la disposition de gamme.

- Appuyer sur **Scales** pour choisir la gamme et la fondamentale avec les boutons sous l’écran.
- Maintenir Scales permet de faire un choix temporaire.
- Maintenir Shift pendant le choix de disposition pour modifier l’organisation des notes.
- Les notes jouées sont signalées par les LED ; les états d’enregistrement peuvent modifier la couleur.
- Delete + pad supprime les occurrences de cette note dans le clip sélectionné. Attention : les notes visibles peuvent ne pas toutes appartenir au clip actuellement sélectionné.

### 5.2 Chords et Chords 2

Ces vues jouent un accord avec un seul pad. La fondamentale est déterminée par la gamme courante et progresse horizontalement. Les réglages de gamme, d’octave et de fondamentale sont partagés avec la vue Play.

La grille d’accords présente les familles suivantes, de bas en haut : triades, dyades/power chords, Sus2, Sus4, accords avec sixte, maj7, neuvième et onzième. La vue Chords 2 est également une vue de jeu avec conversion d’aftertouch enregistrée dans l’extension.

### 5.3 Piano

La grille est organisée comme un clavier de piano :

- les pads blancs représentent les touches blanches ;
- les pads de la couleur de la piste représentent les touches noires ;
- quatre octaves sont disponibles ;
- les réglages de gamme et les fonctions communes de Play s’appliquent.

### 5.4 Drum 64

La vue Drum 64 donne accès à 64 pads pour jouer un instrument de batterie. Les 16 pads de la zone inférieure gauche correspondent aux pads utilisés dans les vues séquenceur de batterie.

### 5.5 Drum, Drum 4 et Drum 8

Ces vues servent au jeu et/ou à la programmation de cellules de batterie. Drum 4 et Drum 8 présentent respectivement quatre ou huit sons à la fois. Les commandes de navigation déplacent la page de sons ou la position dans le clip selon la vue.

La disponibilité des fonctions de mute, solo, couleur et état de cellule dépend de la présence d’un périphérique Drum Machine Bitwig approprié et de son emplacement dans la chaîne de périphériques.

### 5.6 Aftertouch dans les vues de jeu

Le routage de pression est enregistré pour les huit vues de jeu en direct : **Play, Chords, Chords 2, Piano, Drum, Drum 4, Drum 8 et Drum 64**.

Les vues de séquençage/édition (Classic Sequencer, Poly Sequencer et Raindrops) ne sont pas traitées comme des vues de jeu live pour cette conversion : leurs pads servent à éditer ou programmer des notes.

La conversion d’aftertouch existante dans DrivenByMoss (filtre, aftertouch polyphonique mappé, aftertouch canal ou CC configuré selon les options exposées) reste le mécanisme de routage. La couche Push 1 Expression ajoute un traitement logiciel optionnel de la pression, elle ne crée pas une détection XY ou MPE.

## 6. Session et lancement de clips

Appuyer sur **Session** pour afficher la grille de clips. Maintenir le bouton permet de revenir rapidement à la vue Note au relâchement.

- Les 8×8 pads lancent ou enregistrent les clips selon les réglages de lancement de Bitwig.
- Les boutons de scène sous l’écran lancent les scènes.
- Shift + pad/bouton de scène déclenche l’action alternative Bitwig correspondante.
- Select + pad sélectionne un clip ou une scène sans le lancer.
- Shift + Select ouvre la vue d’ensemble (bird’s-eye) ; chaque pad représente une zone de 8×8 clips.
- Les flèches haut/bas font défiler les scènes ; Shift fait défiler par blocs de huit.
- Shift + bouton de piste de la première rangée revient à l’arrangement pour cette piste.
- Fixed Length choisit la longueur des nouveaux clips.
- Clip affiche le clip courant dans l’éditeur.
- Browse maintenu + pad permet de parcourir les clips.
- Delete + pad supprime le clip ; Delete + bouton de scène supprime la scène.
- Le ruban contrôle le crossfader en Session. Shift + toucher le ruban recentre le crossfader.

Un nouvel appui sur Session peut ouvrir les options de vue Session disponibles, notamment Session, Flipped et Scenes. Les modes d’affichage clips/scènes, marqueurs ou mixeur dépendent de la sélection proposée par la version de l’extension et de Bitwig.

## 7. Séquenceurs

Les séquenceurs sont sélectionnés avec **Note**. Les commandes communes suivantes s’appliquent à plusieurs vues :

- Les boutons Page gauche/droite (Device In/Out sur Push 1) déplacent la fenêtre temporelle du clip.
- Les pads ajoutent ou retirent des notes/étapes selon la vue.
- La vélocité de la note est définie par le pad utilisé et les réglages d’accent.
- Pour prolonger une note : maintenir le pad de départ puis appuyer sur un pad adjacent plus à droite.
- Pour dupliquer une note : maintenir Duplicate, choisir la note source, puis les destinations.
- Les boutons de scène modifient la résolution ou la grille selon le séquenceur.
- Shift + pad augmente la répétition de note ; Select + Shift + pad la diminue.
- Select + pad sélectionne une note pour édition.
- Mute + pad bascule le mute de la note dans les vues compatibles.
- Un appui long sur un pad contenant une note ouvre le mode d’édition des propriétés de note. Les notes peuvent être ajoutées/retirées de la sélection ; appuyer sur un pad vide ferme ce mode.

### 7.1 Sequencer / séquenceur de notes

Choisir Sequencer dans le menu Note.

La rangée supérieure représente les pages du clip. La page en lecture est indiquée en vert et la page sélectionnée pour édition en bleu. Les autres pads affichent la grille 8×7 de notes du clip selon la gamme. Maintenir une page puis en choisir une autre peut définir une plage de boucle. Shift + Octave transpose par pas d’échelle ; Select + Octave transpose par octaves.

### 7.2 Poly Sequencer

La moitié inférieure affiche les notes jouables comme dans la vue Play. Jouer une ou plusieurs notes dans cette zone, puis appuyer sur un pad de la zone supérieure pour créer une étape contenant les dernières notes jouées.

### 7.3 Drum Sequencer

Choisir Drum dans le menu Note.

- La grille programme les étapes des sons de batterie.
- Les notes et leurs longueurs sont affichées avec des couleurs différentes.
- Delete + pad de batterie supprime les notes MIDI du clip courant pour ce son.
- Mute/Solo + pad de batterie mute/solo le son lorsque le périphérique Drum Machine est compatible.
- Select + pad de batterie sélectionne le son sans déclencher sa note.
- Browse + pad de batterie ouvre le navigateur pour ce son.
- Octave haut/bas déplace la banque de pads par groupes de 16 ; Shift + Octave par groupes de 4.
- En mode Accent, la zone de longueur de boucle/clip peut afficher des valeurs de vélocité.

Le mode Drum peut proposer quatre dispositions : batterie complète, Drum 4, Drum 8 et Drum 64. Shift et les boutons de scène permettent de passer entre ces dispositions et leurs banques de sons.

### 7.4 Drum 4 et Drum 8

Ces séquenceurs affichent respectivement quatre ou huit sons pour programmer les étapes. Les boutons Page déplacent la position dans le clip.

### 7.5 Drum XoX

La vue Drum XoX organise la grille en trois zones :

- les deux rangées supérieures représentent jusqu’à 16 slots/clips de la piste sélectionnée ;
- les rangées trois et quatre représentent les pads de batterie ;
- les rangées cinq à huit représentent les étapes du son sélectionné, jusqu’à 32 étapes selon la résolution.

Les pads de clips peuvent lancer, sélectionner, supprimer ou dupliquer un clip avec Shift, Select, Delete ou Duplicate. Les pads de batterie sélectionnent un son et ses étapes ; Select évite de déclencher le son. Maintenir Fixed Length permet de régler la longueur de boucle. Les boutons de résolution changent la valeur de pas.

### 7.6 Raindrops

La vue Raindrops génère des notes à partir de trajectoires de gouttes. La rangée inférieure contient les notes jouables ; les pads au-dessus lancent les gouttes. Lorsqu’une goutte atteint la rangée inférieure, la note correspondante est jouée. Des clips longs (par exemple 32 mesures) permettent d’exploiter pleinement la trajectoire, mais des clips plus courts produisent aussi des résultats intéressants.

### 7.7 Program Change et Clip Length

- **Program Change :** les pads envoient des changements de programme ; les boutons de scène changent de banque. Un double appui sur un bouton de scène bascule entre les plages 0–63 et 64–127.
- **Clip Length :** les pads règlent la longueur de boucle du clip sélectionné. Cette vue est notamment utilisée par défaut pour les pistes audio.

## 8. Ruban tactile (Touch Strip)

Le ruban peut être configuré pour plusieurs usages. Ouvrir le réglage avec **Shift + Touch Strip** ou la catégorie de préférences **Ribbon**.

Modes proposés dans le code :

| Mode | Fonction |
|---|---|
| Pitch | Envoie du pitch bend. |
| CC | Envoie le contrôleur MIDI CC sélectionné. |
| CC/Pitch | Mode combiné : une direction du ruban envoie le CC, l’autre le pitch bend. |
| Pitch/CC | Ordre/direction combiné inverse. |
| Fader | Contrôle un fader de volume. |
| Last Touched | Contrôle le dernier paramètre touché. |

La préférence **CC** définit le numéro de contrôleur MIDI utilisé par les modes CC (plage 0–127, valeur initiale 1). La préférence **Function if Note Repeat is active** détermine si le ruban change la période de répétition ou la longueur de note pendant Note Repeat.

En mode Session, le ruban est affecté au crossfader ; Shift + toucher le ruban le recentre. La résolution du pitch bend MIDI est 14 bits dans le chemin de conversion testé. Le comportement physique exact aux extrémités du ruban et la correspondance des LED doivent être confirmés sur le Push réel.

## 9. Note Repeat, Accent et gammes

### Note Repeat

- Repeat active/désactive la répétition de note.
- Appui long sur Repeat ouvre les réglages de répétition.
- Repeat + bouton de scène modifie la période.
- Shift + Repeat + bouton de scène modifie la longueur de note.
- Select + Repeat active/désactive Fill Mode.
- Lorsque Note Repeat est actif, le ruban peut contrôler la période ou la longueur selon la préférence Ribbon.

### Accent

Accent force une vélocité fixe dans les vues compatibles. Un appui long permet de choisir la valeur fixe. Il est recommandé de désactiver Accent pour évaluer la réponse réelle des pads et de leurs courbes de vélocité.

### Gammes et disposition

Scales permet de choisir la gamme et la fondamentale. Shift pendant la sélection permet de modifier la disposition des rangées. Le mode chromatique et une disposition séquentielle peuvent fournir une disposition continue sans décalage entre rangées.

## 10. Préférences Push 1

Les préférences du contrôleur sont globales au contrôleur et ne sont pas nécessairement propres à un projet. Leur disponibilité dépend du code de l’extension installé.

### 10.1 Pads (réglages matériels Push 1)

La catégorie **Pads** comprend les réglages historiques Push 1 :

- **Velocity Curve :** courbe de vélocité du Push.
- **Pad Threshold :** seuil matériel de déclenchement du pad.

Ces paramètres sont transmis au Push via ses commandes de configuration. Ils modifient le comportement matériel/firmware avant que les événements MIDI arrivent dans Bitwig. Ils sont distincts des transformations logicielles de la section **Push 1 Expression**.

Ne pas augmenter le seuil sans raison : un seuil plus élevé peut éviter les déclenchements involontaires, mais peut rendre les frappes légères plus difficiles. Pour une première utilisation, conserver les valeurs connues du matériel et ne modifier qu’un paramètre à la fois.

### 10.2 Push 1 Expression

Cette catégorie regroupe les nouveaux traitements logiciels facultatifs de cette branche.

| Préférence | Valeurs | Valeur par défaut | Effet |
|---|---|---|---|
| Software velocity curve | Hardware only / Softer / More responsive | Hardware only | Applique ou non une deuxième courbe logicielle à la vélocité MIDI reçue. |
| Software aftertouch threshold | 0 à 126 | 0 | Ignore la pression sous le seuil logiciel, puis remappe la plage restante. |
| Software aftertouch curve | Linear / Softer / More responsive | Linear | Modifie la réponse de pression après le seuil. |
| Pressure smoothing | Off / Balanced / Responsive | Off | Lisse la pression par note avec un filtre adaptatif. |
| Encoder acceleration | Off / Low / High | Off | Augmente le changement de valeur lorsque les crans d’un encodeur sont tournés rapidement. |

**Software velocity curve**
- Hardware only : courbe logicielle identité ; le signal reçu du firmware Push est conservé.
- Softer : courbe logicielle plus douce, utile si les valeurs faibles montent trop vite.
- More responsive : augmente la sensibilité aux frappes légères.
- Cette préférence est une seconde étape logicielle. Si le Push applique déjà sa propre courbe, choisir une seconde courbe uniquement si le résultat recherché le justifie.

**Software aftertouch threshold**
- Valeur 0 : aucune zone morte logicielle supplémentaire.
- Valeurs plus élevées : les pressions faibles sont ignorées et la plage au-dessus du seuil est remappée.
- Ce seuil logiciel est indépendant du seuil matériel Push. Éviter de cumuler deux seuils élevés, sous peine de perdre une grande partie de la dynamique de pression.

**Software aftertouch curve**
- Linear : progression linéaire.
- Softer : réponse plus douce aux faibles pressions.
- More responsive : réponse accrue aux faibles pressions.

**Pressure smoothing**
- Off : aucun lissage logiciel supplémentaire ; choix recommandé pour commencer.
- Balanced : lissage adaptatif équilibré.
- Responsive : profil plus réactif, conçu pour conserver davantage les changements rapides.
- Le filtre est maintenu par canal et note, et son état est géré au cycle de vie note-on/note-off. Le lissage ne doit pas retarder ou supprimer les événements note-on/note-off.

**Encoder acceleration**
- Off : un cran garde son incrément nominal, indépendamment de la vitesse de rotation.
- Low : accélération modérée lors des rotations rapides.
- High : accélération plus forte pour parcourir rapidement une grande plage.
- Le calcul est temporel : l’intervalle entre les crans successifs est mesuré séparément pour chacun des onze encodeurs. Les crans ne sont pas supprimés pour simuler l’accélération ; le facteur est appliqué aux deltas relatifs.
- Pour un réglage précis, choisir Off. Pour le mixage et la navigation dans de grandes plages, essayer Low puis High.

**Réglage de départ conseillé**
- Software velocity curve : Hardware only.
- Software aftertouch threshold : 0.
- Software aftertouch curve : Linear.
- Pressure smoothing : Off.
- Encoder acceleration : Low si les grandes plages sont souvent parcourues, sinon Off.

### 10.3 Ribbon

La catégorie Ribbon expose le mode, le numéro de CC et la fonction du ruban lorsque Note Repeat est actif. Valeurs initiales du code : Pitch, CC 1 et Period.

### 10.4 Autres préférences héritées

Selon les options activées par la version DrivenByMoss intégrée, les préférences générales incluent notamment :

- Session : contenu affiché sur les pads, sélection automatique ou non du clip/scène lancé, affichage des slots vides des pistes armées, comportement au lancement d’un slot vide armé.
- Transport : comportement à la pause, répartition des fonctions Record/Automation entre Arrangement et Clip Launcher.
- Play and Sequence : accent fixe, valeur d’accent, quantité de quantification, vue au démarrage, démarrage en Session, affichage des pads hors gamme, notification des accords joués.
- Drum Sequencer : sélection automatique des réglages de drum pad et extinction visuelle des pads vides.
- Workflow : navigation des pistes à plat ou hiérarchique, comportement des flèches, arrêt d’automation à la libération d’un encodeur.
- Browser et favoris : filtres et favoris de périphériques, lorsque ces options sont exposées par Bitwig.

Les intitulés et l’ensemble précis des options héritées doivent être vérifiés dans la fenêtre de préférences de la version effectivement installée. Les réglages spécifiques Push 2 (luminosité écran Push 2, couleurs d’écran Push 2, sensibilité/gain/dynamique Push 2) ne doivent pas être présentés comme des réglages matériels du Push 1.

## 11. Pédales

- **Footswitch 1** transmet la fonction sustain.
- **Footswitch 2** dispose d’un réglage de fonction dans les préférences Workflow/Footswitch 2 de la surface.

Brancher les pédales avant le test, puis vérifier les événements d’appui et de relâchement. Les pédales momentanées et à verrouillage peuvent se comporter différemment selon leur câblage et leur polarité. La compatibilité de chaque pédale et la polarité de chaque prise ne sont pas certifiées par la simulation virtuelle : tester le matériel réel.

## 12. MIDI, expression et traitement des événements

### 12.1 Notes et vélocité

Les pads utilisent des notes MIDI et des valeurs de vélocité MIDI 1.0 (7 bits). La zone des pads de jeu est traitée séparément des autres messages. Les événements de notes ne sont pas destinés à être filtrés par l’accélération des encodeurs.

### 12.2 Aftertouch

Le Push 1 peut transmettre de la pression. L’extension prend en charge le chemin polyphonique par pad et enregistre la conversion de pression dans les huit vues de jeu live. Le résultat envoyé à Bitwig dépend aussi de la configuration de conversion aftertouch de la surface et des possibilités du périphérique instrument.

L’aftertouch n’est pas une mesure de position XY et ne transforme pas le Push 1 en contrôleur MPE XY.

### 12.3 Encodeurs relatifs

Les encodeurs envoient des deltas relatifs signés en codage complément à deux sur 7 bits. L’extension conserve les incréments et leur sens. Le réglage de sensibilité des encodeurs et la nouvelle accélération temporelle sont deux mécanismes distincts : la sensibilité règle l’amplitude générale, l’accélération adapte l’amplitude aux rotations rapides.

### 12.4 Ruban et pitch bend

Le ruban peut envoyer du pitch bend, un CC ou piloter des paramètres Bitwig selon le mode sélectionné. Le chemin de pitch bend conserve la résolution 14 bits (0 à 16383, centre 8192) dans les conversions testées.

### 12.5 Validation MIDI et SysEx

L’extension vérifie les valeurs des messages MIDI reçus avant leur dispatch et contrôle le cadrage SysEx et les octets de données 7 bits. Les messages malformés sont rejetés avant interprétation. Cela protège le chemin de traitement, sans garantir qu’un câble, un pilote ou un périphérique USB défectueux sera réparé.

### 12.6 Optimisation de l’affichage

Sur Push 1, la sortie évite de renvoyer certains états visuels identiques :
- états de LED de pads déjà envoyés ;
- lignes LCD identiques déjà envoyées.

Cette optimisation ne doit pas retarder les notes, le transport, le pitch bend, les CC ou les autres messages musicaux. Les messages musicaux restent transmis directement ; l’optimisation concerne les mises à jour visuelles redondantes.

## 13. Dépannage

| Symptôme | Vérifications |
|---|---|
| Push absent de Bitwig | Câble USB, alimentation, port MIDI, version de l’extension, redémarrage Bitwig. |
| Push visible mais pas de note | Piste instrument sélectionnée, armement, périphérique instrument, port MIDI d’entrée, vue Play/Piano/Drum. |
| Pas de retour LED ou LCD | Port MIDI de sortie, bon port Push 1 (souvent le second), contrôleur ajouté comme Push 1 et non Push 2. |
| Pads trop difficiles à déclencher | Vérifier Accent, courbe matérielle et seuil matériel dans Pads ; changer un réglage à la fois. |
| Pads trop sensibles | Augmenter légèrement le seuil matériel, tester la courbe, vérifier les déclenchements parasites. |
| Aftertouch absent | Vérifier la vue live, la conversion aftertouch, le routage de l’instrument et la préférence de seuil logiciel. Tester avec Threshold 0 et Smoothing Off. |
| Aftertouch trop bruité | Essayer Balanced ; si nécessaire Responsive. Comparer avec Off et éviter un seuil logiciel trop haut. |
| Encodeurs trop lents | Essayer Encoder acceleration Low, puis High. |
| Encodeurs trop rapides/imprécis | Mettre Encoder acceleration sur Off ; utiliser Shift pour les réglages fins. |
| Ruban ne contrôle pas le paramètre voulu | Vérifier Shift + Touch Strip / Ribbon Mode, le numéro de CC et le mode actif (Session, Note Repeat, etc.). |
| Pédale sustain ne fonctionne pas | Tester Footswitch 1, câble, pédale, prise et événements d’appui/relâchement. |
| Pédale 2 ne fait rien | Choisir sa fonction dans Footswitch 2 et vérifier le type de pédale/polarité. |
| Affichage ou LED incomplet après reconnexion | Redémarrer le contrôleur et Bitwig ; les essais de reconnexion physique restent à effectuer sur le matériel réel. |
| Contrôles incohérents après changement de vue | Vérifier le mode actif et refaire un test avec une piste et un clip simples. |

### Procédure de diagnostic reproductible

1. Créer un projet Bitwig vide.
2. Ajouter une piste instrument avec un instrument simple.
3. Armer la piste et sélectionner la vue Play.
4. Tester une note, sa vélocité et son relâchement.
5. Tester la pression avec seuil logiciel 0 et lissage Off.
6. Tester les onze encodeurs en mode Track ou Device.
7. Tester le ruban en mode Pitch.
8. Tester le transport, la Session et un séquenceur.
9. Ajouter les pédales une par une.
10. Modifier ensuite les réglages d’expression, un seul à la fois, et noter les résultats.

## 14. Compatibilité, limites et bonnes pratiques

- Cible de ce manuel : Push 1, Bitwig Studio 4.3.10 et API 17.
- Push 2 conserve son chemin logiciel distinct ; les réglages matériels Push 2 ne s’appliquent pas au Push 1.
- Les fonctions de périphériques et de navigation dépendent des API Bitwig disponibles et du contexte de projet.
- Les options de la surface héritées de DrivenByMoss peuvent varier selon les versions de base intégrées.
- Les valeurs par défaut de Push 1 Expression sont conçues pour préserver le comportement d’origine : courbe de vélocité logicielle identité, seuil logiciel de pression 0, courbe de pression linéaire, lissage Off, accélération Off.
- Pour éviter une double transformation, commencer avec les réglages matériels Push inchangés et les traitements logiciels désactivés.
- Les événements musicaux critiques ne sont pas volontairement mis en attente derrière les mises à jour d’écran/LED.
- Aucun test physique de Push 1 avec Bitwig 4.3.10 n’est revendiqué par la CI virtuelle.

## 15. Références et documentation complémentaire

- Guide DrivenByMoss — Ableton Push : https://github.com/git-moss/DrivenByMoss-Documentation/blob/master/Ableton/Ableton-Push.md
- Guide officiel Ableton — Utiliser Push 1 : https://www.ableton.com/en/live-manual/12/using-push-1/
- Ableton — seuil d’aftertouch Push 1/2 : https://help.ableton.com/hc/en-us/articles/209072349-Push-1-2-Aftertouch
- Ableton — Push User Mode et mapping MIDI : https://help.ableton.com/hc/en-us/articles/209071249-Push-User-Mode-for-custom-MIDI-mappings
- Audit matériel et technique propre à cette branche : [PUSH1-HARDWARE-CAPABILITY-AUDIT.md](PUSH1-HARDWARE-CAPABILITY-AUDIT.md)
- Propriété des sources et overlays : [SOURCE-OWNERSHIP.md](SOURCE-OWNERSHIP.md)
- Qualité MIDI et feuille de route : [MIDI-QUALITY-AND-ROADMAP.md](MIDI-QUALITY-AND-ROADMAP.md)

## 16. Historique de version

### 1.0 — 13 décembre 2026
- Première édition française détaillée pour Push 1 et Bitwig Studio 4.3.10.
- Documentation des modes de jeu, Session, mixage, périphériques, navigateur, séquenceurs, ruban, pédales et préférences.
- Ajout des réglages Push 1 Expression : courbes vélocité/aftertouch, seuil logiciel, lissage de pression et accélération temporelle des onze encodeurs.
- Distinction explicite entre capacités du Push 1, fonctions héritées et limites non validées sur matériel réel.
