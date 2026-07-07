package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class BookWebClientImpl implements BookWebClient {

    private final WebClient webClient;

    public BookWebClientImpl(WebClient.Builder builder, ExternalServiceProperties properties) {
        builder.baseUrl(properties.baseUrl());
        if (properties.token() != null && !properties.token().isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token());
        }

        this.webClient = builder
            .build();
    }

    @Override
    public Mono<BookDto> getBookAsync(Long id) {
        return webClient.get()
            .uri("/books/{id}", id)
            .retrieve()
            .onStatus(HttpStatusCode::is4xxClientError,
                response -> Mono.error(new ClientException(
                    "External service rejected book request for id " + id)))
            .onStatus(HttpStatusCode::is5xxServerError,
                response -> Mono.error(new ClientException(
                    "External service failed while fetching book with id " + id)))
            .bodyToMono(BookApiResponse.class)
            .switchIfEmpty(Mono.error(new ClientException(
                "External service returned empty book response for id " + id)))
            .map(BookDto::from)
            .onErrorMap(WebClientRequestException.class,
                ex -> new ClientException(
                    "External service is unreachable while fetching book with id " + id, ex))
            .onErrorMap(WebClientResponseException.class,
                ex -> new ClientException(
                    "External service returned an invalid book response for id " + id, ex));
    }

    @Override
    public Flux<BookDto> getAllBooksAsync() {
        return webClient.get()
            .uri("/books")
            .retrieve()
            .onStatus(HttpStatusCode::is4xxClientError,
                response -> Mono.error(new ClientException(
                    "External service rejected all books request")))
            .onStatus(HttpStatusCode::is5xxServerError,
                response -> Mono.error(new ClientException(
                    "External service failed while fetching all books")))
            .bodyToFlux(BookApiResponse.class)
            .map(BookDto::from)
            .onErrorMap(WebClientRequestException.class,
                ex -> new ClientException(
                    "External service is unreachable while fetching all books", ex))
            .onErrorMap(WebClientResponseException.class,
                ex -> new ClientException(
                    "External service returned an invalid books response", ex));
    }

    @Override
    public Mono<List<BookDto>> getBooksInParallel(Long id1, Long id2) {
        return Mono.zip(getBookAsync(id1), getBookAsync(id2))
            .map(tuple -> List.of(tuple.getT1(), tuple.getT2()));
    }
}
