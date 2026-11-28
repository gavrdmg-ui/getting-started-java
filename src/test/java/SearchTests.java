import org.junit.jupiter.api.Test;
import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

/**
 * Simple UI test that searches on GitHub and verifies the result.
 * It inherits the Selenide configuration from {@link TestBase}.
 */
public class SearchTests extends TestBase {

    @Test
    void successfulSearchTest() {
        open("https://github.com/search");
        $("[aria-label='Search GitHub']").setValue("qa.guru").pressEnter();
        $("[data-testid='results-list']").shouldHave(text("QA.GURU"));
    }

    @Test
    void searchResultLeadsToRepository() {
        open("https://github.com/search?q=selenide&type=repositories");
        $("[data-testid='results-list'] a[href='/selenide/selenide']")
                .shouldBe(visible)
                .click();
        $("meta[name='octolytics-dimension-repository_nwo']")
                .shouldHave(attribute("content", "selenide/selenide"));
    }

    @Test
    void searchWithImpossibleStarsFilterShowsEmptyState() {
        open("https://github.com/search?q=stars%3A%3C0&type=repositories");
        $("main").shouldHave(text("did not match any repositories"));
    }
}
