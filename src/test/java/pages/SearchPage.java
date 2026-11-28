package pages;

import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import static com.codeborne.selenide.Selenide.$;

public class SearchPage {

    private final SelenideElement searchInput = $("[aria-label='Search GitHub']");

    public SearchPage open() {
        Selenide.open("https://github.com/search");
        return this;
    }

    public SearchResultsPage openResults(String url) {
        Selenide.open(url);
        return new SearchResultsPage();
    }

    public SearchResultsPage searchFor(String query) {
        searchInput.setValue(query).pressEnter();
        return new SearchResultsPage();
    }
}
