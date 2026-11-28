package pages;

import com.codeborne.selenide.SelenideElement;
import static com.codeborne.selenide.Condition.text;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

public class SearchResultsPage {

    private final SelenideElement resultsList = $("[data-testid='results-list']");

    public void shouldHaveResult(String expectedText) {
        resultsList.shouldHave(text(expectedText));
    }

    public void shouldBeEmpty() {
        $("main").shouldHave(text("did not match any repositories"));
    }

    public RepositoryPage openResult(String href) {
        resultsList.$("a[href='" + href + "']").shouldBe(visible).click();
        return new RepositoryPage();
    }
}
