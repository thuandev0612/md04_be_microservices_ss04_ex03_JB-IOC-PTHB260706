package com.example.orderservice.client;

import com.example.orderservice.dto.ProductDTO;
import com.example.orderservice.exception.ProductNotFoundException;
import com.example.orderservice.exception.ProductServiceUnavailableException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class ProductCatalogClient {
    private static final Set<Integer> RETRYABLE_STATUSES = Set.of(408, 429, 500, 502, 503, 504);
    private final DiscoveryClient discovery;
    private final RestClient http;

    public ProductCatalogClient(DiscoveryClient discovery) {
        this.discovery = discovery;
        HttpClient transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(3));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    public ProductDTO getProduct(long id) {
        List<ServiceInstance> instances;
        try {
            instances = discovery.getInstances("PRODUCT-SERVICE");
        } catch (RuntimeException ex) {
            throw new ProductServiceUnavailableException("Không thể tra cứu Product Service qua Eureka.");
        }
        if (instances == null || instances.isEmpty()) {
            throw new ProductServiceUnavailableException("Eureka chưa ghi nhận instance nào của Product Service.");
        }

        for (ServiceInstance instance : instances) {
            try {
                URI uri = UriComponentsBuilder.fromUri(instance.getUri())
                        .pathSegment("api", "v1", "products", Long.toString(id)).build().toUri();
                ProductDTO product = http.get().uri(uri).accept(MediaType.APPLICATION_JSON)
                        .retrieve().body(ProductDTO.class);
                if (!isValidProduct(product, id)) {
                    throw new ProductServiceUnavailableException("Product Service trả về dữ liệu sản phẩm không hợp lệ.");
                }
                return product;
            } catch (ResourceAccessException ex) {
                // Một instance có thể đã dừng trước khi Eureka xóa đăng ký.
                continue;
            } catch (RestClientResponseException ex) {
                int status = ex.getStatusCode().value();
                if (status == 404) {
                    throw new ProductNotFoundException(id);
                }
                if (!RETRYABLE_STATUSES.contains(status)) {
                    throw new ProductServiceUnavailableException("Product Service trả về lỗi HTTP " + status + ".");
                }
            } catch (RestClientException | IllegalArgumentException ex) {
                throw new ProductServiceUnavailableException("Không thể đọc phản hồi từ Product Service.");
            }
        }
        throw new ProductServiceUnavailableException("Không có instance Product Service nào phản hồi thành công.");
    }

    private static boolean isValidProduct(ProductDTO product, long id) {
        if (product == null || product.id() == null || product.id() != id
                || product.name() == null || product.name().isBlank()
                || product.stockQuantity() == null || product.stockQuantity() < 0 || product.price() == null) {
            return false;
        }
        BigDecimal price = product.price().stripTrailingZeros();
        return price.compareTo(BigDecimal.ONE) >= 0 && price.scale() <= 2
                && (long) price.precision() - price.scale() <= 17;
    }
}
