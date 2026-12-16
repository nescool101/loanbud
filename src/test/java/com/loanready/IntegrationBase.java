package com.loanready;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
abstract class IntegrationBase {
    @Autowired MockMvc mvc;
    @Autowired ApplicationRepo apps;
    @Autowired DocumentRepo docs;
    @Autowired SeedData seed;

    @BeforeEach void reset() {
        docs.deleteAll(); apps.deleteAll(); seed.seed();
    }
}
