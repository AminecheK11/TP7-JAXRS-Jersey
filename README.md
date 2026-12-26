# TP 7 : JAX-RS / Jersey

**Réalisé par : Chekkouri Amine**  
**Établissement : EMSI Marrakech**  
**Filière : 5IIR — Informatique et Réseaux**  
**Année universitaire : 2026–2027**

## Objectif et résultats

Ce [TP de MLIAEdu](https://mliaedu.toubkalit.com/student/courses/7/labs/161) expose des comptes bancaires fictifs via une API REST. Le client choisit la représentation JSON ou XML d’une même ressource. Le scénario de vérification crée un compte, modifie son solde et son type, puis contrôle sa disparition après suppression.

**Résultats vérifiés sous Windows 11** — cinq tests Maven réussis, deux cycles CRUD complets et trois comptes de démonstration conservés après les essais.

## Exécution locale

Prévoir un JDK 21 et Maven dans le PATH. Depuis la racine du dépôt, utiliser un premier terminal pour compiler et lancer le JAR.

```powershell
mvn clean verify
java -jar target/ms-banque-1.0.0.jar
```

Dans un second terminal PowerShell 7, après l’affichage des trois comptes, lancer les contrôles suivants.

```powershell
curl.exe -i http://127.0.0.1:8082/banque/comptes -H "Accept: application/json"
curl.exe -i http://127.0.0.1:8082/banque/comptes/1 -H "Accept: application/xml"
./test-api.ps1
```

Le [script de vérification](test-api.ps1) suppose que la base contient les trois comptes initiaux. Il contrôle les statuts, relit les soldes après modification et supprime uniquement les comptes qu’il a créés. Les échanges enregistrés sous `target/http` restent hors du dépôt.

## 1. Création du projet avec Spring Initializr

Le projet Maven `ma.emsi:ms-banque` a été généré avec [Spring Initializr](https://start.spring.io/) et ouvert dans IntelliJ IDEA 2026.1.4. Le [pom.xml](pom.xml) utilise Spring Boot 3.5.16 pour rester sur la génération Jersey 3 du cours. Le poste de test utilise Temurin 21.0.12 et Maven 3.10.0.

| Composant | Rôle |
|---|---|
| Spring Web et Tomcat embarqué | Démarrage du serveur HTTP |
| Jersey et Jakarta REST | Sélection des ressources et des méthodes HTTP |
| Spring Data JPA, Hibernate et H2 | Persistance des comptes en mémoire |
| Lombok et DevTools | Génération des accesseurs et aide au développement |
| Jackson et JAXB | Conversion des représentations JSON et XML |

**Capture 1 — Structure du projet Maven**

![Structure du projet Maven](captures/01-structure.png)

Cette liste de fichiers suivis par Git situe les six classes et interfaces sous le paquet ma.emsi.banque. Les propriétés du serveur et les tests d’intégration disposent de répertoires distincts.


## 2. Configuration de H2 et du serveur

Les [propriétés](src/main/resources/application.properties) limitent le serveur à la boucle locale. La base en mémoire est recréée au démarrage et disparaît à l’arrêt du processus.

**Capture 2 — Connexion JDBC et port HTTP**

![Connexion JDBC et port HTTP](captures/02-base.png)

L’URL JDBC désigne la base banque et le serveur écoute sur 8082. Les deux dernières propriétés activent la console H2 et fixent son chemin.


## 3. Entité JPA Compte

[Compte.java](src/main/java/ma/emsi/banque/Compte.java) porte `@Entity`. La clé `Long id` utilise `@Id` et `@GeneratedValue(strategy = IDENTITY)`. Le solde est un `double` conformément au modèle du cours. La date de création utilise `@Temporal(DATE)` pour conserver le jour civil. Lombok fournit les accesseurs et les constructeurs.

## 4. Énumération TypeCompte

[TypeCompte](src/main/java/ma/emsi/banque/TypeCompte.java) définit `COURANT` puis `EPARGNE`. Avec `@Enumerated(EnumType.ORDINAL)`, H2 conserve respectivement 0 et 1. Changer l’ordre des constantes modifierait l’interprétation des données existantes.

## 5. Dépôt Spring Data JPA

[CompteRepository](src/main/java/ma/emsi/banque/CompteRepository.java) étend `JpaRepository<Compte, Long>`. La ressource exploite `findAll`, `findById`, `save` et `deleteById`. Les modifications et suppressions sont transactionnelles.

## 6. Initialisation des données

Le `CommandLineRunner` de [MsBanqueApplication](src/main/java/ma/emsi/banque/MsBanqueApplication.java) crée trois comptes avec des soldes aléatoires inférieurs à 9 000. Les montants varient à chaque démarrage.

**Capture 3 — Démarrage de Tomcat et données initiales**

![Démarrage de Tomcat et données initiales](captures/03-demarrage.png)

L’extrait du journal du JAR indique le port du serveur et l’URL JDBC. Les trois lignes Compte montrent les identifiants attribués par H2 à deux comptes épargne et un compte courant.

**Capture 4 — Accès à la console H2**

![Accès à la console H2](captures/04-h2.png)

La page de connexion de la console intégrée répond sur le port 8082. Le formulaire propose initialement testdb, une valeur générique à remplacer par `jdbc:h2:mem:banque` pour consulter les comptes.


Ouvrir [la console H2](http://127.0.0.1:8082/h2-console/) avec l’utilisateur local `sa` et le champ de mot de passe vide. La requête suivante permet de consulter les données du processus actif.

```sql
SELECT id, solde, date_creation, type FROM compte ORDER BY id;
```

## 7. Configuration de Jersey

[MyConfig](src/main/java/ma/emsi/banque/MyConfig.java) déclare un bean `ResourceConfig` qui enregistre explicitement `CompteRestJaxRSAPI`. Jersey traite les requêtes sous `/banque`. La ressource est un composant Spring et reçoit son dépôt par constructeur.

## 8. Opérations REST en JSON

Dans [CompteRestJaxRSAPI](src/main/java/ma/emsi/banque/CompteRestJaxRSAPI.java), `@Path` définit le chemin commun, et `@PathParam("id")` extrait l’identifiant de l’URL. Les captures des échanges montrent les requêtes consignées par le script et les réponses brutes de `curl.exe -i`.

| Annotation | Chemin | Résultat vérifié |
|---|---|---|
| `@GET` | `/banque/comptes` | 200 et liste des comptes |
| `@GET` | `/banque/comptes/{id}` | 200 ou 404 |
| `@POST` | `/banque/comptes` | 200 et compte créé |
| `@PUT` | `/banque/comptes/{id}` | 200 et compte modifié, ou 404 |
| `@DELETE` | `/banque/comptes/{id}` | 204 sans corps, ou 404 |

**Capture 5 — GET de la collection JSON**

![GET de la collection JSON](captures/05-liste.png)

La requête demande application/json et reçoit un tableau de trois objets. Les identifiants, soldes et types correspondent au journal de démarrage.

**Capture 6 — GET du premier compte**

![GET du premier compte](captures/06-detail.png)

La requête cible le compte nº 1. Le serveur répond 200 et renvoie un objet de type EPARGNE dont le solde est de 7 538,79.

**Capture 7 — Création d’un compte en JSON**

![Création d’un compte en JSON](captures/07-post.png)

Le corps du POST précise un solde de 5 000, une date et le type EPARGNE. La réponse contient le nouvel identifiant 4, attribué par la base.

**Capture 8 — Modification du compte nº 4**

![Modification du compte nº 4](captures/08-put.png)

Le PUT remplace le solde par 6 250 et le type par COURANT. La réponse conserve l’identifiant 4 et une seconde lecture confirme le montant enregistré.

**Capture 9 — Suppression du compte nº 4**

![Suppression du compte nº 4](captures/09-delete.png)

La requête DELETE vise uniquement la ressource créée pendant le test. Le statut 204 indique que l’opération est terminée sans corps de réponse.

**Capture 10 — Contrôle après suppression**

![Contrôle après suppression](captures/10-introuvable.png)

Le script redemande la même URL après le DELETE. Le statut 404 confirme que le dépôt ne retrouve plus ce compte.


## 9. Négociation des formats JSON et XML

Les dépendances explicites du cours sont `jakarta.xml.bind-api:4.0.0`, `jaxb-runtime:4.0.2` et `jersey-media-jaxb:3.1.1`. L’annotation `@Produces` déclare les formats de sortie sélectionnés par `Accept`. Pour POST et PUT, `@Consumes` précise les formats de corps acceptés via `Content-Type`.

**Capture 11 — Liste des comptes au format XML**

![Liste des comptes au format XML](captures/11-xml.png)

La même route de collection reçoit cette fois l’en-tête Accept avec application/xml. La réponse 200 contient une racine comptes et trois éléments compte, correspondant aux données initiales.


## 10. Racine JAXB et tests XML

L’annotation `@XmlRootElement(name = "compte")` détermine la racine d’un objet seul. Le projet utilise les espaces de noms `jakarta.xml.bind` et `jakarta.persistence` compatibles avec les bibliothèques retenues.

**Capture 12 — Sérialisation XML d’un compte**

![Sérialisation XML d’un compte](captures/12-compte.png)

Le compte nº 1 est représenté sous la racine compte. Son solde et son type sont identiques à ceux du GET JSON, et la date porte le fuseau UTC.

**Capture 13 — Création à partir d’un document XML**

![Création à partir d’un document XML](captures/13-ajout.png)

Jersey lit le document XML du POST et JAXB le convertit en objet Java. H2 attribue l’identifiant 5 au nouveau compte courant de 1 500.

**Capture 14 — Mise à jour en XML**

![Mise à jour en XML](captures/14-modification.png)

Le PUT transforme le compte nº 5 en compte épargne et porte son solde à 2 200. Une lecture JSON indépendante confirme que les deux représentations accèdent au même enregistrement.

**Capture 15 — Fin du cycle XML**

![Fin du cycle XML](captures/15-suppression.png)

Le serveur accepte le DELETE avec une préférence pour XML et répond 204. Le GET de contrôle retourne ensuite 404, et la collection revient à trois comptes.


## Tests automatisés et difficultés rencontrées

**Capture 16 — Distinction des erreurs HTTP**

![Distinction des erreurs HTTP](captures/16-erreurs.png)

Un objet JSON incomplet provoque une réponse 400. Une représentation de sortie indisponible entraîne le statut 406, tandis que le corps texte du POST reçoit le statut 415.

**Capture 17 — Compilation et tests Maven**

![Compilation et tests Maven](captures/17-tests.png)

Le journal de `mvn clean verify` indique cinq tests exécutés sans échec, erreur ni test ignoré. Maven a produit le JAR exécutable et terminé avec BUILD SUCCESS.


Les [tests d’intégration](src/test/java/ma/emsi/banque/MsBanqueApplicationTests.java) démarrent Tomcat sur un port aléatoire avec la base distincte `banque_test`. Un test paramétré couvre le cycle de vie dans les deux formats, y compris PUT et DELETE sur un identifiant absent. Trois autres tests vérifient les entrées incorrectes.

- **Dates** — le démarrage des tests utilisait initialement un autre fuseau que celui du JAR. Les tests passent désormais par la même méthode principale en UTC et vérifient la date après relecture.
- **Gestion des erreurs** — le transfert des erreurs vers le serveur de servlets masquait certains statuts par un 404. La propriété Jersey `setStatusOverSendError` conserve les codes de réponse JAX-RS.

## Conclusion

Le même dépôt JPA alimente les réponses JSON et XML. Les relectures après PUT et DELETE vérifient les changements dans H2 au-delà du seul statut HTTP. La persistance reste volontairement limitée à la durée de vie du serveur local.
