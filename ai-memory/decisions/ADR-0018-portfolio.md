# ADR-0018 : Portefeuille de l'investisseur

- Statut : accepté
- Date : 2027-01-01
- Tâche : BE-32

## Décision

- **Gain compté après le capital** : pour chaque prêt, l'argent remboursé rend d'abord la somme prêtée, et seul le surplus est un gain. Le gain d'un prêt ne compense jamais le capital manquant d'un autre.
- **Investissements toujours visibles** : l'investisseur voit le nom du projet et de l'entreprise qu'il a financés, même si le projet est retiré (`available: false`) ou si l'entreprise n'est plus vérifiée (`verified: false`).
- Seul l'argent confirmé compte. Une demande devient un investissement dès son premier versement confirmé, même si le prêt n'a pas commencé.
- Tous les totaux sont calculés à chaque lecture, jamais enregistrés.

## Conséquences

- Le nom d'une entreprise qui n'est plus vérifiée est montré à ses prêteurs seulement. Ses autres informations restent cachées (ADR-0006).
- L'interface ne doit pas présenter `remaining` comme un gain : il contient le capital et les intérêts encore attendus, sans garantie.
- Le calcul lit tous les investissements d'un investisseur. Il convient à quelques centaines par personne.
- Les totaux supposent une seule devise, XAF. Une deuxième devise demanderait un total par devise.
