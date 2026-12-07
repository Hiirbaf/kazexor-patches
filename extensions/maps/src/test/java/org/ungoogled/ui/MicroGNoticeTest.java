package org.ungoogled.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MicroGNoticeTest {
    @Test
    public void classifyNoticeCoversMissingHiddenAndVisibleStates() {
        assertEquals(MicroG.NoticeKind.MISSING, MicroG.classifyNotice(false, 0));
        assertEquals(MicroG.NoticeKind.MISSING, MicroG.classifyNotice(false, -1));
        assertEquals(MicroG.NoticeKind.NO_VISIBLE_ACCOUNT, MicroG.classifyNotice(true, 0));
        assertEquals(MicroG.NoticeKind.NONE, MicroG.classifyNotice(true, 1));
        assertEquals(MicroG.NoticeKind.NONE, MicroG.classifyNotice(true, 3));
        // Lookup errors must fail quiet and never nag the user.
        assertEquals(MicroG.NoticeKind.NONE, MicroG.classifyNotice(true, -1));
    }

    @Test
    public void hiddenAccountGuidanceMatchesMicroGRE75MenuPath() {
        String vi = MicroG.hiddenAccountGuidance(true);
        assertTrue(vi.contains("Tài khoản → Quyền riêng tư"));
        assertTrue(vi.contains("Cho phép ứng dụng tìm tài khoản"));

        String en = MicroG.hiddenAccountGuidance(false);
        assertTrue(en.contains("Accounts → Privacy"));
        assertTrue(en.contains("Allow apps to find accounts"));
    }
}
