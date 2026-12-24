# Assets du module Patient (repris de DentalPro)

- `icons/lucide` : jeu homogène d'icônes PNG Lucide utilisé par `Theme`.
- `images/avatars` : avatars affichés dans la fiche patient.
- `images/patient` : illustration de l'en-tête du formulaire patient.

Les vues ne doivent pas coder directement ces chemins. Elles passent par `Theme`.

Les images de la vue de connexion de DentalPro ne sont pas reprises : la connexion est assurée par le
socle du projet (`LoginFrame`).

Les PNG Lucide sont distribués sous licence ISC, reproduite dans
`icons/lucide/LICENSE-LUCIDE.txt`.

Exception : `icons/lucide/tooth.png` (menu « Schéma dentaire ») n'est pas une icône Lucide. Elle a été dessinée
pour le projet au même format (PNG 96 × 96, trait noir sur fond transparent) pour être teintée par `Theme`.
