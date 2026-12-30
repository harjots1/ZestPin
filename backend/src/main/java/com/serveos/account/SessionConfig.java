package com.serveos.account;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.support.GenericConversionService;
import org.springframework.core.serializer.support.DeserializingConverter;
import org.springframework.core.serializer.support.SerializationFailedException;
import org.springframework.core.serializer.support.SerializingConverter;

// How saved logins are written to the database and read back.
@Configuration
class SessionConfig {

	private static final Logger log = LoggerFactory.getLogger(SessionConfig.class);

	// Spring Session looks for this exact name.
	@Bean
	GenericConversionService springSessionConversionService() {
		DeserializingConverter reader = new DeserializingConverter(SessionConfig.class.getClassLoader());
		GenericConversionService converter = new GenericConversionService();
		converter.addConverter(Object.class, byte[].class, new SerializingConverter());
		converter.addConverter(byte[].class, Object.class, (bytes) -> {
			try {
				return reader.convert(bytes);
			}
			catch (SerializationFailedException ex) {
				// An update can make old logins unreadable. Those people log in again instead of seeing an error.
				log.warn("Ignored a saved login that can't be read anymore");
				return null;
			}
		});
		return converter;
	}

}
