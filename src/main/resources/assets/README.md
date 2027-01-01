# Assets du module Patient (repris de DentalPro)

- `icons/lucide` : jeu homogène d'icônes PNG Lucide utilisé par `Theme`.
- `images/avatars` : avatars affichés dans la fiche patient.
- `images/patient` : illustration de l'en-tête du formulaire patient.

Les vues ne doivent pas coder directement ces chemins. Elles passent par `Theme`.

Les images de la vue de connexion de DentalPro ne sont pas reprises : la connexion est assurée par le
socle du projet (`LoginFrame`).

- `images/auth/cabinet-connexion.jpg` : photo de la moitié gauche de l'écran de connexion, tirée de la maquette
  de l'écran, sans texte (logo, accroche et pied de page sont dessinés par `LoginFrame`).

Les PNG Lucide sont distribués sous licence ISC, reproduite dans
`icons/lucide/LICENSE-LUCIDE.txt`.
