package com.refrun.service;

import com.refrun.domain.Official;
import com.refrun.repository.OfficialRepository;
import com.refrun.web.dto.Requests.CreateOfficial;
import com.refrun.web.dto.Responses.OfficialResponse;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OfficialService {
    private final OfficialRepository officials;

    public OfficialService(OfficialRepository officials) {
        this.officials = officials;
    }

    @Transactional
    public OfficialResponse create(CreateOfficial request) {
        return OfficialResponse.from(officials.save(new Official(request.name(), request.maxGamesPerWeek())));
    }

    public List<OfficialResponse> list() {
        return officials.findAll(Sort.by("id")).stream().map(OfficialResponse::from).toList();
    }
}
