package com.airtribe.library;

import com.airtribe.library.exception.PatronNotFoundException;
import com.airtribe.library.model.Book;
import com.airtribe.library.model.Branch;
import com.airtribe.library.model.Patron;
import com.airtribe.library.recommend.AuthorAffinityRecommendationStrategy;
import com.airtribe.library.recommend.GenreAffinityRecommendationStrategy;
import com.airtribe.library.support.TestLibrary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Recommendations from borrowing history")
class RecommendationServiceTest {

    private TestLibrary library;
    private Patron asha;
    private Book cleanCode;
    private Book refactoring;
    private Book ddIA;

    @BeforeEach
    void setUp() {
        library = new TestLibrary();
        Branch central = library.addBranch("Central");
        cleanCode = library.addBook("978-1", "Clean Code", "Robert C. Martin", 2008,
                "Software Engineering", central.getBranchId(), 3);
        refactoring = library.addBook("978-2", "Refactoring", "Martin Fowler", 2018,
                "Software Engineering", central.getBranchId(), 3);
        ddIA = library.addBook("978-3", "Designing Data-Intensive Applications", "Martin Kleppmann", 2017,
                "Distributed Systems", central.getBranchId(), 3);
        library.addBook("978-4", "The Design of Everyday Things", "Don Norman", 2013,
                "Design", central.getBranchId(), 3);
        library.addBook("978-5", "Working Effectively with Legacy Code", "Michael Feathers", 2004,
                "Software Engineering", central.getBranchId(), 3);
        library.addBook("978-6", "Streaming Systems", "Martin Kleppmann", 2020,
                "Data Engineering", central.getBranchId(), 3);
        asha = library.patronService.registerPatron("Asha Menon", "asha@example.com");
    }

    private void borrowAndReturn(Book book) {
        var loan = library.lending.checkout(book.getIsbn(), asha.getPatronId());
        library.lending.returnBook(loan.getCopy().getCopyId());
    }

    @Test
    @DisplayName("genre affinity suggests same-genre titles and skips what was already read")
    void genreAffinity() {
        borrowAndReturn(cleanCode);

        List<Book> recommendations = library.recommendationService(new GenreAffinityRecommendationStrategy())
                .recommendFor(asha.getPatronId(), 3);

        assertEquals(2, recommendations.size());
        assertEquals(refactoring.getIsbn(), recommendations.get(0).getIsbn());
        assertFalse(recommendations.stream().anyMatch(book -> book.getIsbn().equals(cleanCode.getIsbn())));
    }

    @Test
    @DisplayName("author affinity puts other titles by a known author first")
    void authorAffinity() {
        borrowAndReturn(ddIA);

        List<Book> recommendations = library.recommendationService(new AuthorAffinityRecommendationStrategy())
                .recommendFor(asha.getPatronId(), 3);

        assertFalse(recommendations.isEmpty());
        assertEquals("Streaming Systems", recommendations.get(0).getTitle());
        assertEquals("Martin Kleppmann", recommendations.get(0).getAuthor());
    }

    @Test
    @DisplayName("the requested limit is respected")
    void limitIsRespected() {
        borrowAndReturn(cleanCode);
        borrowAndReturn(refactoring);

        List<Book> recommendations = library.recommendationService().recommendFor(asha.getPatronId(), 1);

        assertEquals(1, recommendations.size());
    }

    @Test
    @DisplayName("a patron with no history gets no genre-based suggestions")
    void noHistoryMeansNoSuggestions() {
        List<Book> recommendations = library.recommendationService().recommendFor(asha.getPatronId(), 3);

        assertTrue(recommendations.isEmpty());
    }

    @Test
    @DisplayName("recommending for an unknown patron is reported")
    void unknownPatron() {
        assertThrows(PatronNotFoundException.class,
                () -> library.recommendationService().recommendFor("patron-404", 3));
    }
}
