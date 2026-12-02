# Mizan Finance (ميزان فايننس)
> « Comprends tes dépenses, maîtrise ton budget »

Mizan Finance est une application mobile moderne, performante et complète de gestion des finances personnelles et de suivi budgétaire au quotidien, inspirée de l'expérience utilisateur de Money Manager, avec une identité visuelle luxueuse et épurée (palette vert émeraude et or).

---

## 🌟 Fonctionnalités Principales

### 1. Tableau de bord financier (Accueil)
- **Solde net consolidé** : Affichage temps réel du solde de l'ensemble des comptes avec option de masquer/afficher (icône œil).
- **Synthèse du mois** : Revenus du mois (vert), Dépenses du mois (rouge) et Solde net d'épargne.
- **Raccourcis rapides** : Dépense, Revenu, Virement interne, Budgets, Objectifs d'épargne.
- **Alertes intelligentes** : Détection automatique des dépassements de budgets (80%, 90%, 100%+), analyse des postes de dépenses majeurs et évolution des dépenses par rapport au mois précédent.
- **Comparatif mensuel** : Graphique comparatif visuel des flux entrants et sortants.
- **Dernières opérations** : Liste instantanée des 5 dernières opérations avec navigation directe.

### 2. Gestion complète des transactions
- **Types d'opérations** : Dépenses (`EXPENSE`), Revenus (`INCOME`) et Virements internes (`TRANSFER`).
- **Champs détaillés** : Montant, Devise, Catégorie avec icône dédiée, Compte source, Compte destinataire (pour les virements), Date & heure, Description, Mode de paiement (Espèces, Carte, Virement, Autre), Commerçant / Bénéficiaire, Notes.
- **Actions rapides** : Modifier, Dupliquer, Supprimer (avec recalcul dynamique immédiat de tous les soldes et budgets).
- **Recherche instantanée** : Filtre en temps réel par mot-clé, commerçant, description, notes ou catégorie.
- **Filtres de période** : Aujourd'hui, Cette semaine, Ce mois, Mois précédent, Cette année, Tout.
- **Filtres de type** : Tout, Dépenses, Revenus, Virements.

### 3. Gestion multi-comptes
- Prise en charge des comptes : Compte Courant, Espèces / Cash, Compte Épargne, Carte bancaire, Portefeuille électronique, Banque.
- **Règle comptable stricte** :
  `Solde actuel = Solde initial + Revenus + Transferts entrants - Dépenses - Transferts sortants`.
- Les transferts internes débitent le compte source et créditent le compte destinataire sans fausser les dépenses ou revenus globaux.

### 4. Suivi des budgets & Alertes de dépassement
- Budgets par catégorie ou budget mensuel global.
- Barres de progression colorées avec seuils d'alerte :
  - **Vert** : Moins de 80% consommé (Sûr)
  - **Jaune** : 80% à 89% (Alerte d'approche)
  - **Orange** : 90% à 99% (Seuil critique)
  - **Rouge** : 100% et plus (Dépassement)
- Affichage clair du montant alloué, dépensé et restant.

### 5. Statistiques & Analyse financière
- **Graphique Donut interactif** : Répartition des dépenses par catégorie avec calcul exact des pourcentages.
- **Classement des dépenses** : Liste ordonnée des catégories les plus coûteuses avec barres de progression proportionnelles.
- **Moyenne journalière** : Calcul automatique des dépenses moyennes par jour.
- **Comparaison temporelle** : Analyse par période sélectionnée.

### 6. Modules avancés
- **Objectifs d'épargne (Savings Goals)** : Montant cible, montant épargné, date cible, progression en %, et conseil intelligent sur le montant à épargner chaque mois pour atteindre l'objectif à temps.
- **Transactions récurrentes** : Gestion des salaires, loyers, factures d'eau/électricité, forfaits internet et abonnements avec déclenchement manuel ou planifié.
- **Calendrier financier** : Vue mensuelle interactive avec pastilles de couleur pour visualiser les jours de dépenses et de rentrées d'argent.
- **Multi-devises** : Dirham marocain par défaut (`MAD` / `DH`), Euro (`EUR` / `€`), Dollar américain (`USD` / `$`), Livre sterling (`GBP` / `£`) avec conversion temps réel.
- **Bilingue & RTL** : Support du Français et de l'Arabe (العربية) avec basculement automatique de la direction d'affichage en RTL.
- **Mode Sombre (Dark Mode)** : Thème sombre adapté OLED et thème clair minimaliste.
- **Exportation CSV** : Export de toutes les transactions au format tableur CSV (compatible Excel / Google Sheets).
- **Mode Démonstration** : Chargement en un clic de données types réalistes (salaires, loyer, Marjane, carburant, factures Lydec, forfaits IAM) ou réinitialisation complète.

---

## 🛠️ Architecture Technique & Persistence

- **Plateforme** : Android natif (Kotlin + Jetpack Compose + Material Design 3).
- **Persistance locale** : SQLite via **Room Database** avec requêtes réactives `Flow<T>`, DAO découplés et architecture MVVM propre.
- **Synchronisation Cloud / Backend** : Schéma complet PostgreSQL et règles de sécurité Supabase RLS fournis dans le fichier `supabase_schema_mizan_finance.sql`.

---

## 🚀 Lancer l'application et Générer l'APK

### Lancement local
```bash
# Compilation et vérification des sources
gradle assembleDebug

# Exécution des tests unitaires
gradle :app:testDebugUnitTest
```

### Génération de l'APK
```bash
gradle :app:assembleRelease
```
L'APK se trouve ensuite dans :
`app/build/outputs/apk/release/app-release-unsigned.apk` (ou `debug`).
