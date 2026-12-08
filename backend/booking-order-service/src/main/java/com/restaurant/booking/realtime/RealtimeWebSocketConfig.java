package com.restaurant.booking.realtime;

import com.restaurant.booking.security.JwtTokenParser;
import io.netty.channel.ChannelOption;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompReactorNettyCodec;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.tcp.reactor.ReactorNettyTcpClient;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;
import reactor.netty.tcp.TcpSslContextSpec;

import javax.net.ssl.SSLParameters;
import java.util.Arrays;

@Configuration
@ConditionalOnProperty(name = "realtime.enabled", havingValue = "true")
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class RealtimeWebSocketConfig implements WebSocketMessageBrokerConfigurer {
    public static final String ENDPOINT = "/api/v1/realtime";

    private final RabbitProperties rabbit;
    private final JwtTokenParser tokenParser;

    @Value("${realtime.allowed-origins}")
    private String[] allowedOrigins;
    @Value("${realtime.stomp-host}")
    private String stompHost;
    @Value("${realtime.stomp-port}")
    private int stompPort;
    @Value("${realtime.stomp-ssl}")
    private boolean stompSsl;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String[] origins = Arrays.stream(allowedOrigins).map(String::trim)
                .filter(origin -> !origin.isEmpty()).toArray(String[]::new);
        if (Arrays.asList(origins).contains("*")) {
            throw new IllegalArgumentException("REALTIME_ALLOWED_ORIGINS phải chứa các origin cụ thể.");
        }
        registry.setPreserveReceiveOrder(true);
        registry.addEndpoint(ENDPOINT).setAllowedOrigins(origins);
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        registration.setMessageSizeLimit(8 * 1024).setTimeToFirstMessage(10_000);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        ReactorNettyTcpClient<byte[]> tcp = new ReactorNettyTcpClient<>(client -> {
            var configured = client.host(StringUtils.hasText(stompHost) ? stompHost : rabbit.determineHost())
                    .port(stompPort).option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 2_000);
            if (!stompSsl) {
                return configured;
            }
            return configured.secure(ssl -> ssl.sslContext(TcpSslContextSpec.forClient())
                    .handlerConfigurator(handler -> {
                        SSLParameters parameters = handler.engine().getSSLParameters();
                        parameters.setEndpointIdentificationAlgorithm("HTTPS");
                        handler.engine().setSSLParameters(parameters);
                    }));
        }, new StompReactorNettyCodec());
        registry.enableStompBrokerRelay("/topic/")
                .setTcpClient(tcp)
                .setVirtualHost(rabbit.determineVirtualHost() == null ? "/" : rabbit.determineVirtualHost())
                .setClientLogin(rabbit.determineUsername())
                .setClientPasscode(rabbit.determinePassword())
                .setSystemLogin(rabbit.determineUsername())
                .setSystemPasscode(rabbit.determinePassword());
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new RealtimeStompAccess(tokenParser));
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        // JWT cũng phải còn hiệu lực với những đăng ký đã mở từ trước.
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                if (RealtimeStompAccess.ORDERS_TOPIC.equals(SimpMessageHeaderAccessor.getDestination(message.getHeaders()))
                        && !RealtimeStompAccess.isStaff(SimpMessageHeaderAccessor.getUser(message.getHeaders()))) {
                    return null;
                }
                return message;
            }
        });
    }
}
