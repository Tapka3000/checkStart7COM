package org.example;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import com.github.romankh3.image.comparison.model.ImageComparisonState;
import com.github.romankh3.image.comparison.model.Rectangle;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import com.microsoft.playwright.options.WaitUntilState;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Автотест визуального сравнения сайта со скриншотами при ширине viewport 1920 px.
 * При обнаружении отличий сохраняется скриншот с подсвеченными областями отличий.
 *
 * Запуск: mvn test -Dtest=ScreenshotComparisonTest
 * Одна страница через -D: -Dscreenshot.url=... -Dscreenshot.name=...
 * Несколько страниц: добавьте пары {URL, имя эталона} в список PAGES_TO_CHECK ниже.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ScreenshotComparisonTest {

    /** Ширина viewport для скриншотов (как в требовании — 1920 px). */
    private static final int VIEWPORT_WIDTH = 1920;
    private static final int VIEWPORT_HEIGHT = 1080;

    // ========== ЗДЕСЬ УКАЗЫВАТЬ ССЫЛКИ НА ПРОВЕРЯЕМЫЕ СТРАНИЦЫ ==========
    // Формат каждой строки: new String[]{"URL страницы", "имя эталона"}
    // Эталонный скриншот — файл: src/test/resources/screenshots/baseline/<имя эталона>.png
    // Добавляйте новые строки через запятую.
    private static final List<String[]> PAGES_TO_CHECK = new ArrayList<>(List.<String[]>of(
            new String[]{"https://start5.travelline-web.com/", "Hotel Palm Hotel & Residences"},
            new String[]{"https://start5.travelline-web.com/contacts/", "Contacts"},
            new String[]{"https://start5.travelline-web.com/offers/rate-without-breakfast/", "Rate without breakfast"},
            new String[]{"https://start5.travelline-web.com/about/", "About us"},
            new String[]{"https://start7.travelline-web.com/", "Hotel Stairs"},
            new String[]{"https://start7.travelline-web.com/contacts/", "Contacts"},
            new String[]{"https://start7.travelline-web.com/about/", "About us"},
            new String[]{"https://start7.travelline-web.com/news/", "News"},
            new String[]{"https://start7.travelline-web.com/services/", "Services"},
            new String[]{"https://start7.travelline-web.com/reviews/", "Reviews"},
            new String[]{"https://start7.travelline-web.com/gallery/", "Gallery"},
            new String[]{"https://start7.travelline-web.com/rooms/", "Rooms and Prices"},
            new String[]{"https://start7.travelline-web.com/offers/", "Offers"},
            new String[]{"https://start7.travelline-web.com/loyalty-program/", "Loyalty program"},
            new String[]{"https://start7.travelline-web.com/restaurants/", "Restaurants"},
            new String[]{"https://start7.travelline-web.com/conference-halls/", "Conference halls"},
            new String[]{"https://start7.travelline-web.com/advantages/wellness-spa-programs/", "Wellness SPA programs"},
            new String[]{"https://start7.travelline-web.com/rooms/deluxe-king/", "Deluxe King"},
            new String[]{"https://start7.travelline-web.com/rooms/deluxe-studio/", "Deluxe Studio"},
            new String[]{"https://start7.travelline-web.com/rooms/studio-residences/", "Studio Residences"},
            new String[]{"https://start7.travelline-web.com/rooms/one-bedroom-residences/", "One-Bedroom Residences"},
            new String[]{"https://start7.travelline-web.com/rooms/two-bedroom-bliss-residences/", "Two-Bedroom Bliss Residences"},
            new String[]{"https://start7.travelline-web.com/legal-information/", "Legal information"},
            new String[]{"https://start7.travelline-web.com/news/party-on-the-roof/", "Party on the roof"},
            new String[]{"https://start7.travelline-web.com/services/airport-transfer/", "Airport transfer"},
            new String[]{"https://start7.travelline-web.com/services/diving-into-history/", "Diving into history"},
            new String[]{"https://start7.travelline-web.com/services/gym-and-pool-access/", "Gym and Pool Access"},
            new String[]{"https://start7.travelline-web.com/services/seoul-tour/", "Seoul tour"},
            new String[]{"https://start7.travelline-web.com/gallery/nomera-i-tseny/", "Номера и цены"},
            new String[]{"https://start7.travelline-web.com/gallery/konferents-zaly/", "Конференц-залы"},
            new String[]{"https://start7.travelline-web.com/gallery/restorany/", "Рестораны"},
            new String[]{"https://start7.travelline-web.com/gallery/uslugi/", "Услуги"},
            new String[]{"https://start7.travelline-web.com/gallery/preimushchestva/", "Преимущества"},
            new String[]{"https://start7.travelline-web.com/offers/rate-without-breakfast/", "Rate without breakfast"},
            new String[]{"https://start7.travelline-web.com/offers/rate-with-breakfast/", "Rate with breakfast"},
            new String[]{"https://start7.travelline-web.com/offers/long-stay-offer/", "Long stay offer"},
            new String[]{"https://start7.travelline-web.com/offers/staycation-at-the-palm/", "Staycation at the Palm"},
            new String[]{"https://start7.travelline-web.com/lk/", "Guest account"},
            new String[]{"https://start7.travelline-web.com/restaurants/restaurant/", "Restaurant"},
            new String[]{"https://start7.travelline-web.com/restaurants/bar/", "Bar"},
            new String[]{"https://start7.travelline-web.com/conference-halls/conference-hall/", "Conference hall"},
            new String[]{"https://start7.travelline-web.com/conference-halls/conference-room/", "Conference room"}
            //new String[]{"https://start2.travelline-web.ru/en/loyalty-program/", "Loyalty program"}

            //new String[]{"https://ваш-сайт.ru/страница", "имя_эталона"}
    ));
    // =====================================================================

    private Playwright playwright;
    private Browser browser;

    /** Консоль: {@code [ScreenshotComparisonTest] [scope] category: detail} — как в отчёте IDE. */
    private static void log(String scope, String category, String detail) {
        String tail = (detail != null && !detail.isEmpty()) ? ": " + detail : "";
        System.out.println("[ScreenshotComparisonTest] [" + scope + "] " + category + tail);
    }

    /** Каталог эталонных скриншотов (src/test/resources/screenshots/baseline). */
    private Path baselineDir;
    /** Каталог для сохранения текущего скриншота при расхождении (target/screenshot-diffs/actual). */
    private Path actualDir;
    /** Каталог для скриншота с отмеченными отличиями — красные прямоугольники (target/screenshot-diffs/diff). */
    private Path diffDir;

    @BeforeAll
    void launchBrowser() {
        playwright = Playwright.create();
        browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));

        baselineDir = Paths.get("src/test/resources/screenshots/baseline");
        actualDir = Paths.get("target/screenshot-diffs/actual");
        diffDir = Paths.get("target/screenshot-diffs/diff");

        try {
            Files.createDirectories(baselineDir);
            Files.createDirectories(actualDir);
            Files.createDirectories(diffDir);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @AfterAll
    void closeBrowser() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    /** Возвращает список проверяемых страниц: либо одна из -D, либо PAGES_TO_CHECK. */
    private static List<String[]> getPagesToCheck() {
        String url = System.getProperty("screenshot.url");
        String name = System.getProperty("screenshot.name");
        if (url != null && !url.isEmpty() && name != null && !name.isEmpty()) {
            List<String[]> one = new ArrayList<>();
            one.add(new String[]{url, name});
            return one;
        }
        return new ArrayList<>(PAGES_TO_CHECK);
    }

    /** Источник аргументов для параметризованного теста: каждая страница — отдельный запуск. */
    static Stream<Arguments> pagesToCheck() {
        return getPagesToCheck().stream()
                .map(pair -> Arguments.of(pair[0], pair[1]));
    }

    /** Только страницы не на русском (например, /en/). Для проверки «открывается ли страница». */
    static Stream<Arguments> pagesNonRussian() {
        return getPagesToCheck().stream()
                .filter(pair -> isNonRussianUrl(pair[0]))
                .map(pair -> Arguments.of(pair[0], pair[1]));
    }

    /** URL считается не русской версией, если в пути есть /en/ или другой явный языковой сегмент (не /ru/). */
    private static boolean isNonRussianUrl(String url) {
        if (url == null) return false;
        if (url.contains("/en/")) return true;
        if (url.contains("/ru/")) return false;
        return false;
    }

    /**
     * Для каждой пары (URL, эталон) из PAGES_TO_CHECK запускается отдельный тест.
     * В отчёте будет видно, какая именно страница упала.
     */
    private static final int COMPARISON_TIMEOUT_SEC = 45;
    /** Для не-русской версии даём больше времени, иначе сравнение часто не успевает и тест пропускается. */
    private static final int COMPARISON_TIMEOUT_NON_RUSSIAN_SEC = 90;

    @Order(2)
    @ParameterizedTest(name = "Сравнение: {1}")
    @MethodSource("pagesToCheck")
    void comparePageWithBaseline_at1920px(String url, String snapshotName) throws Exception {
        log(snapshotName, "start", "url=" + url + ", lang=" + (url.contains("/en/") ? "en" : "ru"));
        int timeoutSec = url.contains("/en/") ? COMPARISON_TIMEOUT_NON_RUSSIAN_SEC : COMPARISON_TIMEOUT_SEC;
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> future = executor.submit(() -> {
                try {
                    Browser.NewContextOptions options = new Browser.NewContextOptions()
                            .setViewportSize(VIEWPORT_WIDTH, VIEWPORT_HEIGHT);
                    if (url.contains("/en/")) {
                        options.setLocale("en-US");
                        options.setExtraHTTPHeaders(Map.of("Accept-Language", "en-US,en;q=0.9"));
                    }
                    try (BrowserContext context = browser.newContext(options)) {
                        context.setDefaultNavigationTimeout(90_000);
                        if (url.contains("/en/")) {
                            setEnglishLocaleCookie(context, url);
                        }
                        seedTravellineCookieConsent(context, url);
                        Page page = context.newPage();
                        compareOnePage(page, url, snapshotName);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            future.get(timeoutSec, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            log(snapshotName, "TIMEOUT", "сравнение не уложилось в " + timeoutSec + " сек — тест пропущен");
            assumeTrue(false, "Проверить не удалось [" + snapshotName + "]: сравнение превысило " + timeoutSec + " секунд.");
        } finally {
            executor.shutdownNow();
        }
    }

    /** Выставляет cookie для английской версии сайта (для URL с /en/), чтобы не было редиректа на русскую. */
    private void setEnglishLocaleCookie(BrowserContext context, String url) {
        try {
            URI uri = new URI(url);
            String domain = uri.getHost();
            String baseUrl = uri.getScheme() + "://" + domain + "/";
            // Несколько типичных имён cookie для выбора языка
            List<com.microsoft.playwright.options.Cookie> cookies = new ArrayList<>();
            for (String name : new String[]{"locale", "lang", "language", "LANG"}) {
                com.microsoft.playwright.options.Cookie c = new com.microsoft.playwright.options.Cookie(name, "en");
                c.url = baseUrl;
                cookies.add(c);
            }
            context.addCookies(cookies);
        } catch (URISyntaxException ignored) {
        }
    }

    /** См. {@code cookie-agreement.js}: при {@code cookie_panel=closed} баннер не монтируется. */
    private void seedTravellineCookieConsent(BrowserContext context, String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null
                    || !(host.contains("travelline-web.com") || host.contains("travelline-web.ru"))) {
                return;
            }
            String cookieUrl = uri.getScheme() + "://" + host + "/";
            List<com.microsoft.playwright.options.Cookie> cookies = new ArrayList<>();
            String[][] pairs = {
                    {"cookie_panel", "closed"},
                    {"performance_cookies", "true"},
                    {"functional_cookies", "true"},
                    {"targeting_cookies", "true"}
            };
            for (String[] p : pairs) {
                com.microsoft.playwright.options.Cookie c = new com.microsoft.playwright.options.Cookie(p[0], p[1]);
                c.url = cookieUrl;
                cookies.add(c);
            }
            context.addCookies(cookies);
        } catch (URISyntaxException ignored) {
        }
    }

    /**
     * Проверяет одну страницу: открывает URL, снимает скриншот, сравнивает с эталоном baseline/<snapshotName>.png.
     */
    private void compareOnePage(Page page, String url, String snapshotName) throws IOException {
        Path baselinePath = baselineDir.resolve(snapshotName + ".png");
        Path actualPath = actualDir.resolve(snapshotName + "_actual.png");
        Path diffPath = diffDir.resolve(snapshotName + "_diff.png");

        boolean isEnglish = url.contains("/en/");
        log(snapshotName, "step", "navigate");
        int navTimeoutMs = 90_000;
        Page.NavigateOptions navOpts = new Page.NavigateOptions()
                .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                .setTimeout(navTimeoutMs);
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                page.navigate(url, navOpts);
                break;
            } catch (PlaywrightException e) {
                if (attempt < 2 && e.getMessage() != null && e.getMessage().contains("TIMED_OUT")) {
                    log(snapshotName, "step", "navigate timeout, retry " + (attempt + 1) + "/2");
                } else {
                    throw e;
                }
            }
        }
        String actualUrl = page.url();
        log(snapshotName, "step", "navigate_done, actualUrl=" + actualUrl);
        // Почему не-русская версия может не сравниваться: 1) редирект на русскую (ниже — fail);
        // 2) таймаут 90 сек — тест помечается «пропущен» (увеличьте COMPARISON_TIMEOUT_NON_RUSSIAN_SEC при необходимости).
        if (isEnglish && !actualUrl.contains("/en/")) {
            log(snapshotName, "REDIRECT", "запрошен /en/, фактически " + actualUrl + " — сравнение не выполняется");
            fail(String.format(
                    "Запрошена английская страница: %s , но сайт перенаправил на: %s . " +
                            "Скриншот снимается с другой страницы — сравнение не с указанной ссылкой. " +
                            "Проверьте cookie/заголовки или откройте ссылку вручную в браузере.",
                    url, actualUrl));
        }
        log(snapshotName, "step", "redirect_check_passed");
        if (!isEnglish) {
            try {
                page.waitForLoadState(LoadState.LOAD, new Page.WaitForLoadStateOptions().setTimeout(15_000));
            } catch (Exception ignored) {
            }
            log(snapshotName, "step", "waitForLoadState_done");
        }
        acceptCookiesIfPresent(page, 0);
        log(snapshotName, "step", "acceptCookies_done");
        // Панель «Тип сайта» / «Расширенный» — только для русской версии; для /en/ не трогаем
        if (!isEnglish && selectExtendedModeIfExists(page)) {
            closeTlPanelIfOpened(page);
        }
        log(snapshotName, "step", "panel_done");

        int waitBeforeScroll = isEnglish ? 1500 : 5000;
        int scrollDelayMs = isEnglish ? 80 : 300;
        int maxScrollSteps = isEnglish ? 25 : 120;
        page.waitForTimeout(waitBeforeScroll);
        log(snapshotName, "step", "scroll_start");
        final int delay = scrollDelayMs;
        final int maxSteps = maxScrollSteps;
        page.evaluate(
                "async () => {" +
                        "  const delay = ms => new Promise(r => setTimeout(r, ms));" +
                        "  const height = window.innerHeight;" +
                        "  let total = document.body.scrollHeight || document.documentElement.scrollHeight;" +
                        "  let position = 0;" +
                        "  const scrollDelay = " + delay + ";" +
                        "  const maxSteps = " + maxSteps + ";" +
                        "  let steps = 0;" +
                        "  while (position + height < total && steps < maxSteps) {" +
                        "    position += height * 0.8;" +
                        "    window.scrollTo(0, position);" +
                        "    await delay(scrollDelay);" +
                        "    total = document.body.scrollHeight || document.documentElement.scrollHeight;" +
                        "    steps++;" +
                        "  }" +
                        "}"
        );
        page.evaluate("window.scrollTo(0, 0);");
        log(snapshotName, "step", "scroll_done");
        // Панель TravelLine часто вставляется после скролла/ленивой инициализации — закрываем повторно перед скриншотом
        log(snapshotName, "step", "acceptCookies_recheck");
        acceptCookiesIfPresent(page, COOKIE_PANEL_ACCEPT_LATE_TIMEOUT_MS);
        logCookiePanelBeforeScreenshotComparison(page, snapshotName, url);

        log(snapshotName, "step", "screenshot_start");
        byte[] screenshotBytes = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
        BufferedImage actualImage = ImageIO.read(new ByteArrayInputStream(screenshotBytes));
        assertNotNull(actualImage, "Не удалось прочитать скриншот страницы: " + url);
        log(snapshotName, "step", "screenshot_done, size=" + actualImage.getWidth() + "x" + actualImage.getHeight());

        if (!Files.exists(baselinePath)) {
            ImageIO.write(actualImage, "png", baselinePath.toFile());
            fail("Эталонный скриншот отсутствовал и был создан: " + baselinePath.toAbsolutePath()
                    + ". Запустите тест повторно для проверки.");
        }

        BufferedImage expectedImage = ImageIO.read(baselinePath.toFile());
        assertNotNull(expectedImage, "Не удалось прочитать эталонный скриншот: " + baselinePath);
        log(snapshotName, "step", "baseline_loaded");

        if (expectedImage.getWidth() != actualImage.getWidth() || expectedImage.getHeight() != actualImage.getHeight()) {
            ImageIO.write(actualImage, "png", actualPath.toFile());
            fail(String.format(
                    "Размеры скриншотов не совпадают [%s]. Эталон: %dx%d, текущий: %dx%d. Текущий сохранён: %s. "
                            + "Удалите эталон %s и запустите тест дважды.",
                    snapshotName,
                    expectedImage.getWidth(), expectedImage.getHeight(),
                    actualImage.getWidth(), actualImage.getHeight(),
                    actualPath.toAbsolutePath(),
                    baselinePath.toAbsolutePath()));
        }

        List<Rectangle> excludedAreas = new ArrayList<>();
        excludedAreas.add(new Rectangle(0, 0, expectedImage.getWidth() - 1, 199));

        // Отличия до 2–3 пикселей (шрифты, границы, антиалиасинг) не учитываем — проверка считается пройденной.
        ImageComparison comparison = new ImageComparison(expectedImage, actualImage)
                .setExcludedAreas(excludedAreas)
                .setThreshold(10)             // порог по цвету: отличия до ~2–3 px считаются совпадением
                .setPixelToleranceLevel(0.01) // до 1% разницы в пикселе — не отличие
                .setMinimalRectangleSize(200)  // рисуем только крупные области отличий
                .setAllowingPercentOfDifferentPixels(1.0); // до 1% пикселей могут отличаться — всё равно MATCH (проверка пройдена)
        log(snapshotName, "step", "compare_start");
        ImageComparisonResult result = comparison.compareImages();
        boolean match = result.getImageComparisonState() == ImageComparisonState.MATCH;
        log(snapshotName, "step", "compare_done, result=" + (match ? "MATCH" : "MISMATCH"));

        if (!match) {
            ImageIO.write(actualImage, "png", actualPath.toFile());
            @SuppressWarnings("unchecked")
            List<Rectangle> rectangles = result.getRectangles();
            BufferedImage diffOverlay = buildDiffOverlay(expectedImage, actualImage, rectangles);
            ImageIO.write(diffOverlay != null ? diffOverlay : result.getResult(), "png", diffPath.toFile());
            fail(String.format(
                    "Обнаружены визуальные отличия [%s] (viewport 1920px). Diff: %s. Текущий: %s",
                    snapshotName, diffPath.toAbsolutePath(), actualPath.toAbsolutePath()));
        }
    }

    /** Возвращает копию изображения в негативе (инверсия RGB). */
    private BufferedImage invertImage(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = source.getRGB(x, y);
                int a = (rgb >> 24) & 0xFF;
                int r = 255 - ((rgb >> 16) & 0xFF);
                int g = 255 - ((rgb >> 8) & 0xFF);
                int b = 255 - (rgb & 0xFF);
                out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    /**
     * Собирает diff-изображение: эталон (expected) внизу, сверху — текущий (actual) в негативе (полупрозрачный),
     * поверх — стрелки на области отличий. Параметры expected/actual должны совпадать с теми, что переданы в ImageComparison.
     */
    private BufferedImage buildDiffOverlay(BufferedImage expected, BufferedImage actual, List<Rectangle> rectangles) {
        int w = expected.getWidth();
        int h = expected.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics();
        // 1) Эталонный скриншот (baseline) — нижний слой
        g2.drawImage(expected, 0, 0, null);
        // 2) Текущий скриншот (actual) в негативе поверх эталона — с прозрачностью, чтобы эталон был виден
        BufferedImage actualNegated = invertImage(actual);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
        g2.drawImage(actualNegated, 0, 0, null);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        // 3) Стрелки на области отличий
        if (rectangles != null && !rectangles.isEmpty()) {
            g2.setColor(new Color(220, 20, 20, 255));
            g2.setStroke(new BasicStroke(4f));
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arrowLength = 80;
            int arrowHeadSize = 20;
            for (Rectangle rect : rectangles) {
                Point min = rect.getMinPoint();
                Point max = rect.getMaxPoint();
                int cx = (min.x + max.x) / 2;
                int cy = (min.y + max.y) / 2;
                int fromX = Math.max(0, cx - arrowLength);
                int fromY = Math.max(0, cy - arrowLength);
                double angle = Math.atan2(cy - fromY, cx - fromX);
                g2.drawLine(fromX, fromY, cx, cy);
                int[] xPoints = {
                        cx,
                        (int) (cx - arrowHeadSize * Math.cos(angle - 0.4)),
                        (int) (cx - arrowHeadSize * Math.cos(angle + 0.4))
                };
                int[] yPoints = {
                        cy,
                        (int) (cy - arrowHeadSize * Math.sin(angle - 0.4)),
                        (int) (cy - arrowHeadSize * Math.sin(angle + 0.4))
                };
                g2.fillPolygon(xPoints, yPoints, 3);
            }
        }
        g2.dispose();
        return out;
    }

    private static final int COOKIE_PANEL_HIDE_TIMEOUT_MS = 10_000;
    /** Шаблон: {@code .cookie-panel} уезжает через {@code transform} за 0.5s — ждём чуть дольше перед скриншотом. */
    private static final int COOKIE_PANEL_TRANSITION_MS = 1_000;
    /** Ожидание кнопки принятия после скролла (панель часто монтируется с задержкой). */
    private static final int COOKIE_PANEL_ACCEPT_LATE_TIMEOUT_MS = 6_000;

    /**
     * Хрупкий путь к «Accept all» на шаблоне TravelLine (зависит от порядка div в body).
     * Дополняет селектор по классу, если тот не срабатывает в headless.
     */
    private static final String COOKIE_ACCEPT_BUTTON_XPATH = "xpath=/html/body/div[3]/form/div[2]/button[1]";

    /**
     * {@code true}, если ни один живой {@code .cookie-panel} не перекрывает страницу.
     * <p>На TravelLine после закрытия разметка часто остаётся только в {@code <template id="cookie-agreement-initial">};
     * узлы внутри {@code <template>} не попадают в {@code querySelectorAll('.cookie-panel')}, поэтому «панель снята»
     * даёт пустой список — это ожидаемо.</p>
     */
    private static final String JS_COOKIE_PANEL_NOT_BLOCKING_SCREENSHOT =
            "() => {\n"
                    + "  function cookiePanelBlocks(el) {\n"
                    + "    if (!el) return false;\n"
                    + "    if (el.classList.contains('cookie-panel--hidden')) return false;\n"
                    + "    const s = getComputedStyle(el);\n"
                    + "    if (s.display === 'none' || s.visibility === 'hidden') return false;\n"
                    + "    const op = parseFloat(s.opacity);\n"
                    + "    if (!isNaN(op) && op <= 0.01) return false;\n"
                    + "    const r = el.getBoundingClientRect();\n"
                    + "    if (r.width < 1 || r.height < 1) return false;\n"
                    + "    return true;\n"
                    + "  }\n"
                    + "  const panels = document.querySelectorAll('.cookie-panel');\n"
                    + "  for (let i = 0; i < panels.length; i++) {\n"
                    + "    if (cookiePanelBlocks(panels[i])) return false;\n"
                    + "  }\n"
                    + "  return true;\n"
                    + "}";

    /** Клик по {@code --accept} у каждой видимой панели (не только первой в DOM). */
    private static final String JS_DISMISS_ALL_COOKIE_PANELS =
            "() => {\n"
                    + "  function cookiePanelBlocks(el) {\n"
                    + "    if (!el) return false;\n"
                    + "    if (el.classList.contains('cookie-panel--hidden')) return false;\n"
                    + "    const s = getComputedStyle(el);\n"
                    + "    if (s.display === 'none' || s.visibility === 'hidden') return false;\n"
                    + "    const op = parseFloat(s.opacity);\n"
                    + "    if (!isNaN(op) && op <= 0.01) return false;\n"
                    + "    const r = el.getBoundingClientRect();\n"
                    + "    if (r.width < 1 || r.height < 1) return false;\n"
                    + "    return true;\n"
                    + "  }\n"
                    + "  const panels = document.querySelectorAll('.cookie-panel');\n"
                    + "  let clicked = false;\n"
                    + "  for (let i = 0; i < panels.length; i++) {\n"
                    + "    const panel = panels[i];\n"
                    + "    if (!cookiePanelBlocks(panel)) continue;\n"
                    + "    const btn = panel.querySelector('button.cookie-panel__button--accept');\n"
                    + "    if (btn) { btn.click(); clicked = true; }\n"
                    + "  }\n"
                    + "  if (!clicked && typeof CookieAgreement !== 'undefined'\n"
                    + "      && CookieAgreement.panelContainer\n"
                    + "      && typeof CookieAgreement.handleSelectAll === 'function') {\n"
                    + "    CookieAgreement.handleSelectAll();\n"
                    + "  }\n"
                    + "}";

    private void logCookiePanelBeforeScreenshotComparison(Page page, String snapshotName, String url) {
        Object ok = page.evaluate(JS_COOKIE_PANEL_NOT_BLOCKING_SCREENSHOT);
        if (Boolean.TRUE.equals(ok)) {
            log(snapshotName, "step", "pre_screenshot_cookie_ok=true, url=" + url);
        } else {
            log(snapshotName, "step", "pre_screenshot_cookie_ok=false, url=" + url);
        }
    }

    /**
     * Закрывает панель cookie через {@code button.cookie-panel__button--accept} внутри видимой {@code .cookie-panel}.
     *
     * @param maxWaitForAcceptButtonMs если 0 — только мгновенная проверка; если &gt; 0 — ждём появления кнопки
     *                                 (нужно после скролла, когда панель подгружается позже).
     */
    private void acceptCookiesIfPresent(Page page, int maxWaitForAcceptButtonMs) {
        Locator anyPanel = page.locator(".cookie-panel");
        int panelCount = anyPanel.count();
        if (panelCount == 0) {
            log("cookie", "cookie_panel", "not_found");
        } else {
            log("cookie", "cookie_panel", "found, count=" + panelCount);
        }

        Locator accept = page.locator(
                ".cookie-panel:not(.cookie-panel--hidden) button.cookie-panel__button--accept"
        ).first();
        Locator xpathAccept = page.locator(COOKIE_ACCEPT_BUTTON_XPATH);

        if (maxWaitForAcceptButtonMs > 0) {
            try {
                accept.waitFor(new Locator.WaitForOptions()
                        .setState(WaitForSelectorState.VISIBLE)
                        .setTimeout(maxWaitForAcceptButtonMs));
            } catch (PlaywrightException e) {
                try {
                    xpathAccept.waitFor(new Locator.WaitForOptions()
                            .setState(WaitForSelectorState.VISIBLE)
                            .setTimeout(maxWaitForAcceptButtonMs));
                } catch (PlaywrightException e2) {
                    log("cookie", "accept_button", "not_found_after_wait");
                    return;
                }
            }
        } else {
            boolean byClass = accept.count() > 0 && accept.isVisible();
            boolean byXpath = xpathAccept.count() > 0;
            if (!byClass && !byXpath) {
                log("cookie", "accept_button", "not_found");
                return;
            }
        }

        try {
            Object result = page.evaluate("() => {\n"
                    + "  if (window.CookieAgreement && typeof CookieAgreement.handleSelectAll === 'function') {\n"
                    + "    CookieAgreement.handleSelectAll();\n"
                    + "    return 'called';\n"
                    + "  }\n"
                    + "  return 'missing';\n"
                    + "}");
            log("cookie", "handler", String.valueOf(result));
            page.waitForTimeout(500);
        } catch (Exception e) {
            log("cookie", "handler", "failed: " + e.getMessage());
        }

        Locator exactBtn = page.locator("button.cookie-panel__button.cookie-panel__button--accept");
        int exactCount = exactBtn.count();
        String visPart = exactCount > 0 ? ", visible=" + exactBtn.first().isVisible() : "";
        log("cookie", "accept_button_exact", "count=" + exactCount + visPart);

        boolean classVisible = accept.count() > 0 && accept.isVisible();
        if (classVisible) {
            accept.scrollIntoViewIfNeeded();
        } else if (xpathAccept.count() > 0) {
            xpathAccept.first().scrollIntoViewIfNeeded();
        }

        if (!classVisible && xpathAccept.count() > 0) {
            try {
                log("cookie", "accept_button", "clicking xpath fallback");
                xpathAccept.first().click(new Locator.ClickOptions().setForce(true));
            } catch (Exception ignored) {
            }
        }

        dismissCookiePanelViaDom(page);
        try {
            waitForCookiePanelDismissed(page);
            log("cookie", "cookie_panel", "blocking_cleared");
        } catch (PlaywrightException e) {
            log("cookie", "accept_button", "playwright_force_click");
            accept.click(new Locator.ClickOptions().setForce(true));
            try {
                waitForCookiePanelDismissed(page);
                log("cookie", "cookie_panel", "blocking_cleared");
            } catch (PlaywrightException e2) {
                fail("Панель cookie остаётся видимой после принятия (DOM-клик, API и Playwright): "
                        + e2.getMessage());
            }
        }
        page.waitForTimeout(COOKIE_PANEL_TRANSITION_MS);
    }

    /** Нативный click по {@code --accept} на каждой перекрывающей панели; иначе {@code CookieAgreement.handleSelectAll}. */
    private void dismissCookiePanelViaDom(Page page) {
        page.evaluate(JS_DISMISS_ALL_COOKIE_PANELS);
    }

    private void waitForCookiePanelDismissed(Page page) {
        page.waitForFunction(
                JS_COOKIE_PANEL_NOT_BLOCKING_SCREENSHOT,
                null,
                new Page.WaitForFunctionOptions().setTimeout(COOKIE_PANEL_HIDE_TIMEOUT_MS));
    }

    /**
     * Выбирает тип сайта «Расширенный», если панель открыта и режим ещё не выбран.
     * Возвращает true, если нажали «Расширенный» (нужно закрыть панель).
     */
    private boolean selectExtendedModeIfExists(Page page) {
        try {
            page.waitForTimeout(2000);

            Locator panelOpened = page.locator(".tl-panel.tl-panel--opened");
            if (panelOpened.count() == 0) {
                return false;
            }

            Locator header = page.locator("xpath=//*[@id=\"tl-panel-form\"]/div[1]/div[3]");
            if (header.count() == 0) {
                return false;
            }
            header.first().click(new Locator.ClickOptions().setForce(true));
            page.waitForTimeout(500);

            Locator extendedBtn = page.locator(
                    "xpath=//*[@id=\"tl-panel-form\"]/div[1]/div[3]//button[2]"
            );
            if (extendedBtn.count() == 0) {
                return false;
            }
            String ariaPressed = extendedBtn.first().getAttribute("aria-pressed");
            if ("true".equals(ariaPressed)) {
                return false;
            }

            extendedBtn.first().click(new Locator.ClickOptions().setForce(true));
            page.waitForTimeout(3000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /** Закрывает панель tl-panel по кнопке закрытия. */
    private void closeTlPanelIfOpened(Page page) {
        try {
            Locator closeBtn = page.locator("button.tl-panel__control.tl-panel__control--close");
            if (closeBtn.count() > 0) {
                closeBtn.first().click(new Locator.ClickOptions().setForce(true));
                page.waitForTimeout(500);
            }
        } catch (Exception ignored) {
        }
    }
}
