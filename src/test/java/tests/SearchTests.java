package tests;

import base.TestBase;
import org.junit.jupiter.api.Test;
import pages.SearchPage;

/**
 * Simple UI test that searches on GitHub and verifies the result.
 * It inherits the Selenide configuration from {@link TestBase}.
 */
public class SearchTests extends TestBase {

    private final SearchPage searchPage = new SearchPage();

    @Test
    void successfulSearchTest() {
        searchPage.open().searchFor("qa.guru")
                .shouldHaveResult("NO-SUCH-TEXT");
    }

    @Test
    void searchResultLeadsToRepository() {
        searchPage.openResults("https://github.com/search?q=selenide&type=repositories")
                .openResult("/selenide/selenide")
                .shouldBeRepository("selenide/selenide");
    }

    @Test
    void searchWithImpossibleStarsFilterShowsEmptyState() {
        searchPage.openResults("https://github.com/search?q=stars%3A%3C0&type=repositories")
                .shouldBeEmpty();
    }
}
this is not java {{
