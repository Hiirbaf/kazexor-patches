package org.ungoogled.ui;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SearchAdsTest {
    public static final class FakeRow {
        public final int c;
        public final String label;

        FakeRow(int oneofCase, String label) {
            this.c = oneofCase;
            this.label = label;
        }
    }

    @Test
    public void filtersCase5AndCase10SponsoredRowsWhileKeepingOrganicRows() {
        FakeRow organic1 = new FakeRow(1, "Coffee Shop");
        FakeRow adRow = new FakeRow(5, "Sponsored Pin Ad");
        FakeRow organic2 = new FakeRow(2, "Restaurant");
        FakeRow sponsoredListing = new FakeRow(10, "Visit Site Sponsored Card");

        List<FakeRow> all = Arrays.asList(organic1, adRow, organic2, sponsoredListing);

        List<?> filtered = SearchAds.filter(all, true);
        assertEquals(2, filtered.size());
        assertSame(organic1, filtered.get(0));
        assertSame(organic2, filtered.get(1));

        List<?> unfiltered = SearchAds.filter(all, false);
        assertEquals(4, unfiltered.size());
    }

    public static final class FakePlacemark2649 {
        private final boolean ad;
        public final String label;

        FakePlacemark2649(boolean ad, String label) {
            this.ad = ad;
            this.label = label;
        }

        public boolean cx() {
            return ad;
        }
    }

    @Test
    public void filtersMaps2649PlacemarksUsingResolvedHasAdMethod() {
        FakePlacemark2649 organic1 = new FakePlacemark2649(false, "Organic Cafe");
        FakePlacemark2649 sponsored = new FakePlacemark2649(true, "Sponsored Hotel");
        FakePlacemark2649 organic2 = new FakePlacemark2649(false, "Organic Bakery");

        List<FakePlacemark2649> all = Arrays.asList(organic1, sponsored, organic2);
        List<?> filtered = SearchAds.filterWithAdMethod(all, true, "cx");
        assertEquals(2, filtered.size());
        assertSame(organic1, filtered.get(0));
        assertSame(organic2, filtered.get(1));

        List<?> unfiltered = SearchAds.filterWithAdMethod(all, false, "cx");
        assertEquals(3, unfiltered.size());
    }
}
