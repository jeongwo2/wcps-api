package com.ruda.wcp.global.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.ruda.wcp.module.adminportal.content.dto.ContentDtos;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardSearchRequest;

class LikePatternTest {

    @Test
    void searchConditionsPreserveBlankAndEscapedPatterns() {
        var faq = new ContentDtos.FaqSearch();
        var inquiry = new OpsDtos.InquirySearch();
        var file = new OpsDtos.FileSearch();
        var doc = new DevDocSearchRequest();
        var standard = new StandardSearchRequest();

        for (String keyword : new String[] {null, "", "   "}) {
            faq.setKeyword(keyword);
            inquiry.setKeyword(keyword);
            file.setKeyword(keyword);
            doc.setKeyword(keyword);
            standard.setKeyword(keyword);
            assertNull(faq.getKeywordPattern());
            assertNull(inquiry.getKeywordPattern());
            assertNull(file.getKeywordPattern());
            assertNull(doc.getKeywordPattern());
            assertNull(standard.getKeywordPattern());
        }

        String keyword = "  Ab\\%_C  ";
        String expected = "%ab\\\\\\%\\_c%";
        faq.setKeyword(keyword);
        inquiry.setKeyword(keyword);
        file.setKeyword(keyword);
        doc.setKeyword(keyword);
        standard.setKeyword(keyword);
        assertEquals(expected, faq.getKeywordPattern());
        assertEquals(expected, inquiry.getKeywordPattern());
        assertEquals(expected, file.getKeywordPattern());
        assertEquals(expected, doc.getKeywordPattern());
        assertEquals(expected, standard.getKeywordPattern());
    }
}
