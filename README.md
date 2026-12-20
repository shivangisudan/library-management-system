# Library Management System (Low-Level Design)

A console library system written in plain Java for the Airtribe *Library Management System - Low-Level Design Problem*.

The brief asks for a design that demonstrates OOP, SOLID and design patterns rather than persistence, so the system is
built around a small, explicit object model with in-memory repositories and no external services. All three optional
extensions (multi-branch support, reservations with notification, recommendations) are implemented.

## Features

### Core requirements

| Requirement | Where it lives |
| --- | --- |
| `Book` with title, author, ISBN, publication year (and genre, used by the recommender) | `model/Book` (immutable, validating `Book.Builder`) |
| Add, remove and update books in the inventory | `CatalogService#addBook`, `#addCopy`, `#removeBook`, `#updateBook` |
| Search by title, author or ISBN (and combinations) | `search/*SearchStrategy`, `CatalogService#search` |
| `Patron` with registration, updates and borrowing history | `model/Patron`, `PatronService` |
| Track borrowing history | `Patron#getBorrowingHistory`, `LoanRepository#findByPatron` |
| Book checkout and return | `LendingService#checkout`, `#returnBook` |
| Inventory of available and borrowed copies | `BookRepository#availableCount/#borrowedCount`, `CatalogService#availableCopies` |

### Optional extensions

| Extension | Implementation |
| --- | --- |
| Multi-branch support | `model/Branch`, `BranchRepository`; every `BookCopy` belongs to exactly one branch and checkout can be branch-scoped |
| Transfers between branches | `CatalogService#transfer` (moves only available copies, refuses to over-draw a branch) |
| Reservations for titles that are out | `ReservationService#reserve`, FIFO queue per ISBN in `ReservationRepository` |
| Notification when a reserved book is available | Observer pattern: `ReservationObserver`, `LoggingReservationObserver`, `InMemoryReservationObserver` |
| Recommendations from borrowing history | Strategy pattern: `GenreAffinityRecommendationStrategy`, `AuthorAffinityRecommendationStrategy` |

## Class diagram

```mermaid
classDiagram
    class Book {
        -String isbn
        -String title
        -String author
        -int publicationYear
        -String genre
        +withTitle() Book
        +withAuthor() Book
    }
    class BookCopy {
        -String copyId
        -String branchId
        -Status status
        +markBorrowed()
        +markAvailable()
        +moveTo(branchId)
    }
    class Branch {
        -String branchId
        -String name
    }
    class Patron {
        -String patronId
        -String name
        -String email
        -int maxLoans
        -List~Loan~ borrowingHistory
        +recordLoan(loan)
        +hasReachedLoanLimit() bool
    }
    class Loan {
        -String loanId
        -LocalDate borrowedOn
        -LocalDate dueOn
        -LocalDate returnedOn
        -Status status
        +close(date)
        +isOverdue(date) bool
    }
    class Reservation {
        -String reservationId
        -Status status
        +markReady()
        +markFulfilled()
        +cancel()
    }
    class BookRepository
    class BranchRepository
    class PatronRepository
    class LoanRepository
    class ReservationRepository
    class CatalogService
    class PatronService
    class LendingService
    class ReservationService
    class RecommendationService
    class LibraryService
    class BookSearchStrategy
    class RecommendationStrategy
    class ReservationObserver

    Book "1" --> "1..*" BookCopy : has copies
    Branch "1" --> "0..*" BookCopy : holds
    Patron "1" --> "0..*" Loan : history
    BookCopy "1" --> "0..1" Loan : current loan
    Book "1" --> "0..*" Reservation : queue per ISBN
    CatalogService --> BookRepository
    CatalogService --> BranchRepository
    CatalogService --> BookSearchStrategy
    PatronService --> PatronRepository
    LendingService --> BookRepository
    LendingService --> PatronRepository
    LendingService --> LoanRepository
    LendingService --> ReservationService
    ReservationService --> ReservationRepository
    ReservationService --> ReservationObserver
    RecommendationService --> RecommendationStrategy
    RecommendationService --> BookRepository
    LibraryService --> CatalogService
    LibraryService --> PatronService
    LibraryService --> LendingService
    LibraryService --> ReservationService
    LibraryService --> RecommendationService
```

Reading the diagram: a `Book` is the bibliographic record and owns one or more physical `BookCopy` objects, each of
which sits in exactly one `Branch`. A `Loan` connects a copy to a `Patron` for a fixed period, and a `Reservation`
queues a patron against a title. Services hold the behaviour and depend on repositories through their constructors;
`LibraryService` is the composition root that wires everything together.

## Design patterns

| Pattern | Where | Why it is used |
| --- | --- | --- |
| **Strategy** | `BookSearchStrategy` (title, author, ISBN, composite) and `RecommendationStrategy` (genre affinity, author affinity) | New search modes and recommendation rules are added without touching `CatalogService` or `RecommendationService`; each rule is a small, testable class. |
| **Observer** | `ReservationObserver` with `LoggingReservationObserver` and `InMemoryReservationObserver` | `ReservationService` publishes "reserved book is ready" without knowing whether the notice goes to a log, an inbox or a push service. Observers can be added or removed at runtime. |
| **Factory** | `BookFactory`, `LoanFactory` | Centralises validation, defaults and id generation so a book or loan can never be created half-initialised, and the loan period is decided in one place. |
| **Builder** | `Book.Builder` | A book has five fields and must stay immutable; the builder keeps construction readable and validates the invariants once, at `build()`. |

## SOLID

| Principle | How this code follows it |
| --- | --- |
| Single responsibility | Models hold state and their own invariants, repositories only store and query, services hold one process each (catalogue, patrons, lending, reservations, recommendations). |
| Open/closed | Adding a search mode or recommendation rule means adding a class that implements the interface; no existing service changes. |
| Liskov substitution | Every `BookSearchStrategy` and `RecommendationStrategy` implementation is usable wherever the interface is expected; tests exercise them through the interface. |
| Interface segregation | `BookSearchStrategy`, `RecommendationStrategy` and `ReservationObserver` are one-method interfaces, so no implementer is forced to write methods it does not need. |
| Dependency inversion | Services depend on repository objects passed into their constructors, not on static singletons, which is what lets the tests build a fresh library with a fixed clock. |

## OOP concepts used

- **Encapsulation**: every field is private; state changes go through methods that enforce the rules (`BookCopy#markBorrowed`, `Loan#close`, `Patron#recordLoan`, `Reservation#markReady`).
- **Inheritance**: `LibraryException` is the base of a small exception hierarchy (`BookNotFoundException`, `DuplicateIsbnException`, `MaxLoansExceededException`, ...), so callers can catch broadly or precisely.
- **Polymorphism**: `CatalogService#search` and `RecommendationService#recommendFor` run whatever strategy was injected; the reservation service runs whatever observers are registered.
- **Abstraction**: interfaces define the contracts (`BookSearchStrategy`, `RecommendationStrategy`, `ReservationObserver`) and the services hide the storage details behind repositories.

## Rules the code enforces

- An ISBN is unique in the catalogue; a title cannot be catalogued twice.
- A title with copies on loan cannot be removed.
- A copy can have at most one active loan, and returning the same copy twice is refused.
- A patron cannot hold more copies than their borrowing limit (default 5, configurable per patron).
- A reservation can be placed only when no copy is available; duplicates by the same patron are refused.
- Reservations are served first come, first served; a returned copy is held for the patron at the head of the queue until they collect it or cancel.
- Transfers move only available copies and refuse to move more copies than a branch actually has.
- Every state change is logged through SLF4J (Logback on the console).

## Project layout

```
src/main/java/com/airtribe/library
├── LibraryApplication.java        console walkthrough of every feature
├── model/                         Book, BookCopy, Branch, Patron, Loan, Reservation
├── repository/                    in-memory stores for books, branches, patrons, loans, reservations
├── search/                        BookSearchStrategy + title, author, ISBN and composite strategies
├── recommend/                     RecommendationStrategy + genre and author affinity strategies
├── observer/                      ReservationObserver + logging and in-memory implementations
├── factory/                       BookFactory, LoanFactory
├── service/                       CatalogService, PatronService, LendingService, ReservationService,
│                                  RecommendationService and the LibraryService facade
├── exception/                     LibraryException and its subclasses
└── util/                          IdGenerator

src/test/java/com/airtribe/library
├── support/TestLibrary.java       fixture: real repositories + services + fixed clock
├── CatalogServiceTest.java        catalogue, search, inventory, transfers
├── PatronServiceTest.java         registration and updates
├── LendingServiceTest.java        checkout, return, limits, overdue
├── ReservationServiceTest.java    queue, notification, holds, cancellation
└── RecommendationServiceTest.java recommendations from history
```

## Build, test and run

Requires JDK 17+ and Maven 3.9+.

```bash
mvn clean test          # compile and run the 40 unit tests
mvn compile exec:java   # run the console walkthrough
```

`mvn package` also produces `target/library-management-system.jar` with `LibraryApplication` as its main class
(Logback and SLF4J need to be on the classpath when running the jar directly).

## Test results

```
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.609 s -- in com.airtribe.library.CatalogServiceTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.121 s -- in com.airtribe.library.LendingServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.043 s -- in com.airtribe.library.PatronServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.075 s -- in com.airtribe.library.RecommendationServiceTest
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.056 s -- in com.airtribe.library.ReservationServiceTest
[INFO] Tests run: 40, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Sample run

```
21:26:44.726 INFO  [main] c.a.l.service.ReservationService - Registered reservation observer LoggingReservationObserver

=== 1. Branches ===
21:26:44.740 INFO  [main] c.a.library.service.CatalogService - Added branch branch-1 ('Central Library')
21:26:44.740 INFO  [main] c.a.library.service.CatalogService - Added branch branch-2 ('Riverside Branch')
Branches: Central Library (branch-1), Riverside Branch (branch-2)

=== 2. Cataloguing books ===
21:26:44.758 INFO  [main] c.a.library.service.CatalogService - Catalogued 'Clean Code' (ISBN 978-0132350884) with 2 copy/copies at branch branch-1
21:26:44.758 INFO  [main] c.a.library.service.CatalogService - Catalogued 'The Pragmatic Programmer' (ISBN 978-0135957059) with 1 copy/copies at branch branch-1
21:26:44.758 INFO  [main] c.a.library.service.CatalogService - Catalogued 'Refactoring' (ISBN 978-0134757599) with 1 copy/copies at branch branch-2
21:26:44.758 INFO  [main] c.a.library.service.CatalogService - Catalogued 'Designing Data-Intensive Applications' (ISBN 978-1491950357) with 1 copy/copies at branch branch-2
  Book{isbn='978-0132350884', title='Clean Code', author='Robert C. Martin', year=2008, genre='Software Engineering'}
  Book{isbn='978-0135957059', title='The Pragmatic Programmer', author='David Thomas', year=2019, genre='Software Engineering'}
  Book{isbn='978-0134757599', title='Refactoring', author='Martin Fowler', year=2018, genre='Software Engineering'}
  Book{isbn='978-1491950357', title='Designing Data-Intensive Applications', author='Martin Kleppmann', year=2017, genre='Distributed Systems'}

=== 3. Search by title, author and ISBN ===
Title contains 'design': [Designing Data-Intensive Applications]
Author contains 'martin': [Clean Code, Refactoring, Designing Data-Intensive Applications]
ISBN 9780132350884: [Clean Code]
Title 'refactoring' AND author 'fowler': [Refactoring]

=== 4. Patrons ===
21:26:44.771 INFO  [main] c.a.library.service.PatronService - Registered patron patron-1 ('Asha Menon', asha@example.com)
21:26:44.771 INFO  [main] c.a.library.service.PatronService - Registered patron patron-2 ('Rahul Iyer', rahul@example.com)
21:26:44.772 INFO  [main] c.a.library.service.PatronService - Registered patron patron-3 ('Meera Nair', meera@example.com)
21:26:44.773 INFO  [main] c.a.library.service.PatronService - Updated patron patron-2 to 'Rahul S. Iyer' (rahul.iyer@example.com)
  Patron{patronId='patron-1', name='Asha Menon', email='asha@example.com', maxLoans=5}
  Patron{patronId='patron-2', name='Rahul S. Iyer', email='rahul.iyer@example.com', maxLoans=5}
  Patron{patronId='patron-3', name='Meera Nair', email='meera@example.com', maxLoans=2}

=== 5. Checkout and return ===
21:26:44.783 INFO  [main] c.a.library.service.LendingService - Checked out copy copy-1 of 'Clean Code' to patron patron-1 (loan loan-1, due 2027-01-03)
Asha borrowed 'Clean Code' (loan loan-1, due 2027-01-03)
Available copies of Clean Code: 1, on loan: 1
21:26:44.794 INFO  [main] c.a.library.service.LendingService - Returned copy copy-1 of 'Clean Code' by patron patron-1 (loan loan-1)
After return, available copies: 2
Asha's borrowing history: 1 loan(s)

=== 6. Reservation with notification ===
21:26:44.798 INFO  [main] c.a.library.service.LendingService - Checked out copy copy-3 of 'The Pragmatic Programmer' to patron patron-2 (loan loan-2, due 2027-01-03)
Rahul holds the only copy of The Pragmatic Programmer, so none is available
Removing a title that is on loan is refused: 'The Pragmatic Programmer' still has copies on loan and cannot be removed
21:26:44.806 INFO  [main] c.a.l.service.ReservationService - Reservation res-1 queued for patron patron-3 on 'The Pragmatic Programmer' (queue position 1)
Meera reserved it: Reservation{id='res-1', isbn='978-0135957059', patron='patron-3', status=WAITING}
Returning Rahul's copy should notify Meera...
21:26:44.808 INFO  [main] c.a.library.service.LendingService - Returned copy copy-3 of 'The Pragmatic Programmer' by patron patron-2 (loan loan-2)
21:26:44.808 INFO  [main] c.a.l.service.ReservationService - Reservation res-1 for patron patron-3 is ready (ISBN 978-0135957059)
21:26:44.809 INFO  [main] c.a.l.o.LoggingReservationObserver - NOTIFICATION -> patron patron-3 : reserved title 'The Pragmatic Programmer' (ISBN 978-0135957059) is now available; reservation res-1 is ready for pickup
Reservation status now: READY

=== 7. Reservation blocks other patrons until it is used ===
Asha cannot take it: 'The Pragmatic Programmer' is being held for another patron
21:26:44.813 INFO  [main] c.a.l.service.ReservationService - Reservation res-1 fulfilled by patron patron-3
21:26:44.813 INFO  [main] c.a.library.service.LendingService - Checked out copy copy-3 of 'The Pragmatic Programmer' to patron patron-3 (loan loan-3, due 2027-01-03)
Meera collected it: loan-3
21:26:44.814 INFO  [main] c.a.library.service.LendingService - Returned copy copy-3 of 'The Pragmatic Programmer' by patron patron-3 (loan loan-3)

=== 8. Transfers between branches ===
Copies of Clean Code at Riverside before: 0
21:26:44.816 INFO  [main] c.a.library.service.CatalogService - Transferred copy copy-1 of 'Clean Code' from branch-1 to branch-2
Copies of Clean Code at Riverside after: 1

=== 9. Recommendations from borrowing history ===
21:26:44.817 INFO  [main] c.a.library.service.LendingService - Checked out copy copy-5 of 'Designing Data-Intensive Applications' to patron patron-1 (loan loan-4, due 2027-01-03)
```

## Assumptions and limitations

- **No persistence**, as the brief specifies: repositories are in-memory and reset on every run. They are the only
  place that knows how data is stored, so a database-backed implementation could replace them without touching the
  services.
- **Single-threaded**: the repositories use plain `LinkedHashMap`s. Thread safety would be a repository concern
  (synchronised maps or a database) rather than something to sprinkle through the services.
- **Notifications** are delivered to observers; the shipped implementations write a log line and record the notice in
  memory. No email or push provider is wired in, since the brief keeps external APIs out of scope.
- **Fines are not modelled**: loans expose `isOverdue` and the lending service lists overdue loans, but charging for
  late returns would need a pricing policy the brief does not specify.
- **Reservation expiry** is not modelled: a ready reservation holds the copy until the patron collects it or cancels.
