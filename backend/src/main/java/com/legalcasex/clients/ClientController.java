package com.legalcasex.clients;

import com.legalcasex.clients.dto.ClientDtos.ClientRequest;
import com.legalcasex.clients.dto.ClientDtos.ClientResponse;
import com.legalcasex.clients.dto.ClientDtos.ClientSummary;
import com.legalcasex.clients.dto.ClientDtos.CommunicationRequest;
import com.legalcasex.clients.dto.ClientDtos.CommunicationResponse;
import com.legalcasex.common.PageResponse;
import com.legalcasex.common.enums.Enums.ClientStatus;
import com.legalcasex.common.enums.Enums.ClientType;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public PageResponse<ClientResponse> list(@RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) ClientType type,
                                             @RequestParam(required = false) ClientStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return clientService.list(keyword, type, status, page, size);
    }

    @GetMapping("/summaries")
    public List<ClientSummary> summaries() {
        return clientService.summaries();
    }

    @GetMapping("/me")
    public ClientResponse mine() {
        return clientService.getMine();
    }

    @GetMapping("/{id}")
    public ClientResponse get(@PathVariable Long id) {
        return clientService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public ClientResponse create(@Valid @RequestBody ClientRequest request) {
        return clientService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientRequest request) {
        return clientService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN')")
    public void archive(@PathVariable Long id) {
        clientService.archive(id);
    }

    @GetMapping("/{id}/communications")
    public PageResponse<CommunicationResponse> communications(@PathVariable Long id,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "10") int size) {
        return clientService.communications(id, page, size);
    }

    @PostMapping("/{id}/communications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FIRM_ADMIN','ADVOCATE','LEGAL_ASSISTANT')")
    public CommunicationResponse addCommunication(@PathVariable Long id,
                                                  @Valid @RequestBody CommunicationRequest request) {
        return clientService.addCommunication(id, request);
    }
}
