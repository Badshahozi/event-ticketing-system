package com.eventtix.web;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Guards the website files: no browser dialogs, no inline code (the CSP forbids it), valid input patterns. */
class WebAssetsTest {
    private static String read(String name) throws IOException {
        try (var in = WebAssetsTest.class.getResourceAsStream("/web/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test void noBrowserDialogsInTheScript() throws IOException {
        String js = read("app.js");
        for (String banned : new String[] {"prompt(", "confirm(", "alert("}) {
            assertFalse(Pattern.compile("(?<![A-Za-z.])" + Pattern.quote(banned)).matcher(js).find(), banned + " would open a plain browser box; use dialog() or confirmBox()");
        }
    }

    @Test void noInlineScriptsOrStylesInThePage() throws IOException {
        String html = read("index.html");
        assertFalse(Pattern.compile("<script(?![^>]*\\bsrc=)[^>]*>").matcher(html).find(), "inline <script>");
        assertFalse(html.contains("<style"), "inline <style>");
        assertFalse(Pattern.compile("\\sstyle=").matcher(html).find(), "style attribute");
        assertFalse(Pattern.compile("\\son[a-z]+=").matcher(html).find(), "inline event handler");
    }

    @Test void theScriptNeverBuildsInlineStylesOrHandlers() throws IOException {
        String js = read("app.js");
        assertFalse(Pattern.compile("\\sstyle=").matcher(js).find(), "a style= attribute in generated HTML would be blocked by the CSP");
        assertFalse(Pattern.compile("\\son(click|change|submit|input)=").matcher(js).find(), "inline handlers are blocked by the CSP");
        assertFalse(js.contains("eval("), "eval is blocked by the CSP");
    }

    @Test void everythingFromTheServerIsEscapedBeforeItIsShown() throws IOException {
        String js = read("app.js");
        assertTrue(js.contains("const esc ="));
        // every ${...} that prints a field of an API object must go through esc() or be a number/known helper
        Matcher m = Pattern.compile("\\$\\{(e|b|t|p|a|s|n|r)\\.(name|venue|description|eventName|customer|username|code|seatName|owner|detail|promoCode|id|eventId|status|state|role)\\}").matcher(js);
        assertFalse(m.find(), "unescaped server text: " + (m.find(0) ? m.group() : ""));
    }

    @Test void reportsAreShownAsTextNotAsHtml() throws IOException {
        String js = read("app.js");
        assertTrue(js.contains("textContent = r.content"));
        assertFalse(js.contains("innerHTML = r.content"));
    }

    @Test void patternAttributesAreValidForTheBrowser() throws IOException {
        Matcher m = Pattern.compile("pattern=\"([^\"]*)\"").matcher(read("index.html"));
        int found = 0;
        while (m.find()) {
            found++;
            String p = m.group(1);
            assertDoesNotThrow(() -> Pattern.compile(p), p);
            assertFalse(p.matches(".*[^\\\\]-\\].*"), "unescaped dash before ] in " + p);
        }
        assertTrue(found >= 1);
    }

    @Test void everyFileThePageUsesExists() throws IOException {
        String html = read("index.html");
        Matcher m = Pattern.compile("(?:src|href)=\"([^\"#]+)\"").matcher(html);
        while (m.find()) assertNotNull(WebAssetsTest.class.getResourceAsStream("/web/" + m.group(1)), m.group(1));
    }
}
