package com.example.helpdesk.service.attachment;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/** DIP : le service ne sait pas où sont stockés les fichiers (disque, S3, ...). */
public interface AttachmentStorage {
    /** Enregistre le fichier et retourne son identifiant de stockage. */
    String save(MultipartFile file) throws IOException;

    Resource load(String storedName);
}
