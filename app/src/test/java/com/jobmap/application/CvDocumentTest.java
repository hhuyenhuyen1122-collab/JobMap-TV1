package com.jobmap.application;

import com.jobmap.core.model.Applicant;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CvDocumentTest {
    @Test
    public void acceptsDocumentTypesFromTv1() {
        assertTrue(CvDocument.supports("application/pdf"));
        assertTrue(CvDocument.supports("application/msword"));
        assertTrue(CvDocument.supports("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
        assertFalse(CvDocument.supports("image/png"));
        assertFalse(CvDocument.supports(null));
    }

    @Test
    public void readsDocumentAtSizeLimit() throws IOException {
        byte[] contents = {1, 2, 3};
        assertArrayEquals(contents, CvDocument.readBounded(new ByteArrayInputStream(contents), contents.length));
    }

    @Test(expected = IOException.class)
    public void rejectsStreamOverLimit() throws IOException {
        CvDocument.readBounded(new ByteArrayInputStream(new byte[8193]), 8192);
    }

    @Test(expected = IOException.class)
    public void rejectsEmptyDocument() throws IOException {
        CvDocument.readBounded(new ByteArrayInputStream(new byte[0]), CvDocument.MAX_BYTES);
    }

    @Test
    public void keepsTv3StatusLabelsAndHandlesUnknownValue() {
        for (int i = 0; i < Applicant.ALL.length; i++) {
            assertEquals(Applicant.LABELS[i], CandidateApplicationRepository.statusLabel(Applicant.ALL[i]));
        }
        assertEquals("Chưa xác định", CandidateApplicationRepository.statusLabel(null));
        assertEquals("Chưa xác định", CandidateApplicationRepository.statusLabel("WITHDRAWN"));
    }
}
