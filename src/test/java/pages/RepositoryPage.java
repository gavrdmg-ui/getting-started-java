package pages;

import static com.codeborne.selenide.Condition.attribute;
import static com.codeborne.selenide.Selenide.$;

public class RepositoryPage {

    public void shouldBeRepository(String nameWithOwner) {
        $("meta[name='octolytics-dimension-repository_nwo']")
                .shouldHave(attribute("content", nameWithOwner));
    }
}
