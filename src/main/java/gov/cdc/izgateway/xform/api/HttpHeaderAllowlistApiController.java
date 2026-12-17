package gov.cdc.izgateway.xform.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import gov.cdc.izgateway.security.AccessControlRegistry;
import gov.cdc.izgateway.xform.model.HttpHeaderAllowlist;
import gov.cdc.izgateway.xform.security.Roles;
import gov.cdc.izgateway.xform.services.HttpHeaderAllowlistService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import lombok.extern.java.Log;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.logging.Level;

@Log
@Lazy(false)
@RestController
public class HttpHeaderAllowlistApiController extends BaseApiController {
    private final HttpHeaderAllowlistService httpHeaderAllowlistService;

    @Autowired
    public HttpHeaderAllowlistApiController(
            HttpHeaderAllowlistService httpHeaderAllowlistService,
            AccessControlRegistry registry
    ) {
        this.httpHeaderAllowlistService = httpHeaderAllowlistService;
        registry.register(this);
    }

    @RolesAllowed({Roles.ADMIN})
    @GetMapping("/api/v1/http-header-allowlist/{uuid}")
    public ResponseEntity<HttpHeaderAllowlist> getHttpHeaderAllowlistByUUID(@PathVariable UUID uuid) {
        HttpHeaderAllowlist entity = httpHeaderAllowlistService.getObject(uuid);
        if (entity == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(entity, HttpStatus.OK);
    }

    @RolesAllowed({Roles.ADMIN})
    @PutMapping("/api/v1/http-header-allowlist/{uuid}")
    public ResponseEntity<HttpHeaderAllowlist> updateHttpHeaderAllowlist(
            @PathVariable UUID uuid,
            @Valid @RequestBody HttpHeaderAllowlist updatedEntry
    ) {
        updatedEntry.setId(uuid);
        httpHeaderAllowlistService.update(updatedEntry);
        return new ResponseEntity<>(updatedEntry, HttpStatus.OK);
    }

    @RolesAllowed({Roles.ADMIN})
    @GetMapping("/api/v1/http-header-allowlist")
    public ResponseEntity<String> getHttpHeaderAllowlistList(
            @RequestParam(required = false) String nextCursor,
            @RequestParam(required = false) String prevCursor,
            @RequestParam(defaultValue = "false") Boolean includeInactive,
            @RequestParam(defaultValue = "10") int limit
    ) {
        try {
            return processList(httpHeaderAllowlistService.getList(), nextCursor, prevCursor, includeInactive, limit);
        } catch (JsonProcessingException e) {
            log.log(Level.SEVERE, e.getMessage(), e);
            return new ResponseEntity<>(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @RolesAllowed({Roles.ADMIN})
    @PostMapping("/api/v1/http-header-allowlist")
    public ResponseEntity<HttpHeaderAllowlist> createHttpHeaderAllowlist(
            @Valid @RequestBody() HttpHeaderAllowlist entry
    ) {
        httpHeaderAllowlistService.create(entry);
        return new ResponseEntity<>(entry, HttpStatus.OK);
    }

    @RolesAllowed({Roles.ADMIN})
    @DeleteMapping("/api/v1/http-header-allowlist/{uuid}")
    public ResponseEntity<HttpHeaderAllowlist> deleteHttpHeaderAllowlist(
            @PathVariable UUID uuid
    ) {
        httpHeaderAllowlistService.delete(uuid);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
