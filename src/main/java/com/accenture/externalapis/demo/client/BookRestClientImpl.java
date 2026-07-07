package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class BookRestClientImpl implements BookRestClient {

    private final RestClient restClient;

    public BookRestClientImpl(RestClient.Builder builder, ExternalServiceProperties properties) {
        builder.baseUrl(properties.baseUrl());
        if (properties.token() != null && !properties.token().isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token());
        }

        this.restClient = builder
            .build();
    }

    @Override
    public BookDto getBook(Long id) {
        try {
            BookApiResponse response = restClient.get()
                .uri("/books/{id}", id)
                .retrieve()
                .body(BookApiResponse.class);

            if (response == null) {
                throw new ClientException("External service returned empty book response for id " + id);
            }

            return BookDto.from(response);
        } catch (HttpClientErrorException ex) {
            throw new ClientException("External service rejected book request for id " + id, ex);
        } catch (HttpServerErrorException ex) {
            throw new ClientException("External service failed while fetching book with id " + id, ex);
        } catch (ResourceAccessException ex) {
            throw new ClientException("External service is unreachable while fetching book with id " + id, ex);
        } catch (RestClientException ex) {
            throw new ClientException("External service returned an invalid book response for id " + id, ex);
        }
    }

    @Override
    public List<BookDto> getAllBooks() {
        try {
            BookApiResponse[] responses = restClient.get()
                .uri("/books")
                .retrieve()
                .body(BookApiResponse[].class);

            if (responses == null) {
                throw new ClientException("External service returned empty books response");
            }

            return Arrays.stream(responses)
                .map(BookDto::from)
                .toList();
        } catch (HttpClientErrorException ex) {
            throw new ClientException("External service rejected all books request", ex);
        } catch (HttpServerErrorException ex) {
            throw new ClientException("External service failed while fetching all books", ex);
        } catch (ResourceAccessException ex) {
            throw new ClientException("External service is unreachable while fetching all books", ex);
        } catch (RestClientException ex) {
            throw new ClientException("External service returned an invalid books response", ex);
        }
    }
}
