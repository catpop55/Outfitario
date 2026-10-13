package com.outfitario.legal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, Long> {

    Optional<LegalDocument> findFirstByDocTypeAndLocaleAndCurrentTrue(String docType, String locale);
}
