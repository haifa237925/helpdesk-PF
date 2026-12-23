package com.example.helpdesk.service;

import com.example.helpdesk.repository.AppUserRepository;
import com.example.helpdesk.repository.AttachmentRepository;
import com.example.helpdesk.repository.TicketRepository;
import com.example.helpdesk.service.attachment.AttachmentServiceImpl;
import com.example.helpdesk.service.attachment.AttachmentStorage;
import com.example.helpdesk.service.attachment.FileSystemAttachmentStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceImplTest {

    @Mock AttachmentRepository attachments;
    @Mock TicketRepository tickets;
    @Mock AppUserRepository users;
    @Mock AttachmentStorage storage;
    @InjectMocks AttachmentServiceImpl service;

    @Test
    void rejectsForbiddenExtension() {
        MockMultipartFile exe = new MockMultipartFile("file", "virus.exe", "application/octet-stream", "x".getBytes());

        assertThatThrownBy(() -> service.store(1L, exe, 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non autorisé");
        verifyNoInteractions(storage, attachments);
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.txt", "text/plain", new byte[0]);

        assertThatThrownBy(() -> service.store(1L, empty, 1L)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fileSystemStorageSavesAndReloadsFile(@TempDir Path dir) throws Exception {
        FileSystemAttachmentStorage fs = new FileSystemAttachmentStorage(dir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "bonjour".getBytes());

        String stored = fs.save(file);
        Resource resource = fs.load(stored);

        assertThat(stored).doesNotContain("note");               // le nom réel est un UUID
        assertThat(Files.readString(resource.getFile().toPath())).isEqualTo("bonjour");
    }

    @Test
    void fileSystemStorageRefusesPathTraversal(@TempDir Path dir) {
        FileSystemAttachmentStorage fs = new FileSystemAttachmentStorage(dir.toString());

        assertThatThrownBy(() -> fs.load("../secret.txt")).isInstanceOf(IllegalArgumentException.class);
    }
}
