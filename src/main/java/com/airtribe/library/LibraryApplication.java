package com.airtribe.library;

import com.airtribe.library.factory.BookFactory;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.Loan;
import com.airtribe.library.model.Patron;
import com.airtribe.library.model.Reservation;
import com.airtribe.library.search.AuthorSearchStrategy;
import com.airtribe.library.search.CompositeSearchStrategy;
import com.airtribe.library.search.IsbnSearchStrategy;
import com.airtribe.library.search.TitleSearchStrategy;
import com.airtribe.library.service.LibraryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Console walkthrough of the Library Management System.
 *
 * <p>It exercises every required feature (catalogue, search, patrons, checkout,
 * return, inventory) and the three optional extensions (branches and transfers,
 * reservations with notification, recommendations) in one readable script.</p>
 */
public final class LibraryApplication {

    private static final Logger log = LoggerFactory.getLogger(LibraryApplication.class);

    private LibraryApplication() {
    }

    public static void main(String[] args) {
        LibraryService library = new LibraryService();

        heading("1. Branches");
        Branch central = library.catalog().addBranch("Central Library");
        Branch riverside = library.catalog().addBranch("Riverside Branch");
        System.out.println("Branches: " + central.getName() + " (" + central.getBranchId() + "), "
                + riverside.getName() + " (" + riverside.getBranchId() + ")");

        heading("2. Cataloguing books");
        Book cleanCode = BookFactory.createBook("978-0132350884", "Clean Code",
                "Robert C. Martin", 2008, "Software Engineering");
        Book pragmatic = BookFactory.createBook("978-0135957059", "The Pragmatic Programmer",
                "David Thomas", 2019, "Software Engineering");
        Book refactoring = BookFactory.createBook("978-0134757599", "Refactoring",
                "Martin Fowler", 2018, "Software Engineering");
        Book designingData = BookFactory.createBook("978-1491950357", "Designing Data-Intensive Applications",
                "Martin Kleppmann", 2017, "Distributed Systems");

        library.catalog().addBook(cleanCode, central.getBranchId(), 2);
        library.catalog().addBook(pragmatic, central.getBranchId(), 1);
        library.catalog().addBook(refactoring, riverside.getBranchId(), 1);
        library.catalog().addBook(designingData, riverside.getBranchId(), 1);
        library.catalog().getAllBooks().forEach(book -> System.out.println("  " + book));

        heading("3. Search by title, author and ISBN");
        System.out.println("Title contains 'design': "
                + titles(library.catalog().search(new TitleSearchStrategy("design"))));
        System.out.println("Author contains 'martin': "
                + titles(library.catalog().search(new AuthorSearchStrategy("martin"))));
        System.out.println("ISBN 9780132350884: "
                + titles(library.catalog().search(new IsbnSearchStrategy("9780132350884"))));
        System.out.println("Title 'refactoring' AND author 'fowler': "
                + titles(library.catalog().search(CompositeSearchStrategy.allOf(
                        new TitleSearchStrategy("refactoring"), new AuthorSearchStrategy("fowler")))));

        heading("4. Patrons");
        Patron asha = library.patrons().registerPatron("Asha Menon", "asha@example.com");
        Patron rahul = library.patrons().registerPatron("Rahul Iyer", "rahul@example.com");
        Patron meera = library.patrons().registerPatron("Meera Nair", "meera@example.com", 2);
        library.patrons().updatePatron(rahul.getPatronId(), "Rahul S. Iyer", "rahul.iyer@example.com");
        library.patrons().listPatrons().forEach(patron -> System.out.println("  " + patron));

        heading("5. Checkout and return");
        Loan ashaLoan = library.lending().checkout(cleanCode.getIsbn(), asha.getPatronId(), central.getBranchId());
        System.out.println("Asha borrowed '" + ashaLoan.getCopy().getBook().getTitle()
                + "' (loan " + ashaLoan.getLoanId() + ", due " + ashaLoan.getDueOn() + ")");
        System.out.println("Available copies of Clean Code: " + library.catalog().availableCount(cleanCode.getIsbn())
                + ", on loan: " + library.catalog().borrowedCount(cleanCode.getIsbn()));
        library.lending().returnBook(ashaLoan.getCopy().getCopyId());
        System.out.println("After return, available copies: " + library.catalog().availableCount(cleanCode.getIsbn()));
        System.out.println("Asha's borrowing history: " + library.lending().loanHistory(asha.getPatronId()).size()
                + " loan(s)");

        heading("6. Reservation with notification");
        Loan rahulLoan = library.lending().checkout(pragmatic.getIsbn(), rahul.getPatronId(), central.getBranchId());
        System.out.println("Rahul holds the only copy of The Pragmatic Programmer, so none is available");
        try {
            library.catalog().removeBook(pragmatic.getIsbn());
        } catch (RuntimeException ex) {
            System.out.println("Removing a title that is on loan is refused: " + ex.getMessage());
        }
        Reservation reservation = library.reservations().reserve(pragmatic.getIsbn(), meera.getPatronId());
        System.out.println("Meera reserved it: " + reservation);
        System.out.println("Returning Rahul's copy should notify Meera...");
        library.lending().returnBook(rahulLoan.getCopy().getCopyId());
        System.out.println("Reservation status now: "
                + library.reservations().readyReservations().get(0).getStatus());

        heading("7. Reservation blocks other patrons until it is used");
        try {
            library.lending().checkout(pragmatic.getIsbn(), asha.getPatronId(), central.getBranchId());
        } catch (RuntimeException ex) {
            System.out.println("Asha cannot take it: " + ex.getMessage());
        }
        Loan meeraLoan = library.lending().checkout(pragmatic.getIsbn(), meera.getPatronId());
        System.out.println("Meera collected it: " + meeraLoan.getLoanId());
        library.lending().returnBook(meeraLoan.getCopy().getCopyId());

        heading("8. Transfers between branches");
        System.out.println("Copies of Clean Code at Riverside before: "
                + library.catalog().availableCopies(cleanCode.getIsbn(), riverside.getBranchId()).size());
        library.catalog().transfer(cleanCode.getIsbn(), central.getBranchId(), riverside.getBranchId(), 1);
        System.out.println("Copies of Clean Code at Riverside after: "
                + library.catalog().availableCopies(cleanCode.getIsbn(), riverside.getBranchId()).size());

        heading("9. Recommendations from borrowing history");
        library.lending().checkout(designingData.getIsbn(), asha.getPatronId(), riverside.getBranchId());
        library.lending().returnBook(
                library.lending().activeLoans(asha.getPatronId()).get(0).getCopy().getCopyId());
        System.out.println("Asha has read: " + asha.borrowedIsbns());
        System.out.println("Recommended for Asha: " + titles(
                library.recommendations().recommendFor(asha.getPatronId(), 3)));

        heading("10. Inventory snapshot");
        for (Book book : library.catalog().getAllBooks()) {
            System.out.printf("  %-45s available=%d borrowed=%d total=%d%n",
                    book.getTitle(),
                    library.catalog().availableCount(book.getIsbn()),
                    library.catalog().borrowedCount(book.getIsbn()),
                    library.catalog().copiesOf(book.getIsbn()).size());
        }
        System.out.println("Active loans: " + library.lending().allActiveLoans().size());
        System.out.println("Open reservations: " + library.reservations().allReservations().size());

        log.info("Library Management System demo finished");
    }

    private static List<String> titles(List<Book> books) {
        return books.stream().map(Book::getTitle).toList();
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }
}
