package com.sky.config;

import io.swagger.util.Json;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@Slf4j
public class RedisConfiguration {
    @Bean
    public RedisTemplate<String,Object> redisTemplate(RedisConnectionFactory redisConnectionFactory){
        log.info("开始创建自定义redisTemplate");
        //创建redisTemplate的Json序列化器
        GenericJackson2JsonRedisSerializer genericJackson2JsonRedisSerializer=
                new GenericJackson2JsonRedisSerializer();
        //创建初始redisTemplate,后面个性化定制
        RedisTemplate<String,Object> redisTemplate=new RedisTemplate<String,Object>();
        //设置redisTemplate的redis连接工厂对象
        redisTemplate.setConnectionFactory(redisConnectionFactory);
        //设置key序列化为String
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());
        //设置value序列化为json
        redisTemplate.setValueSerializer(genericJackson2JsonRedisSerializer);
        redisTemplate.setHashValueSerializer(genericJackson2JsonRedisSerializer);
        return redisTemplate;
    }
}
