package com.outfito.backend.service;

import com.outfito.backend.repository.OrderRepository;
import com.outfito.backend.repository.ProductRepository;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.data.jpa.repository.Query;

class SearchQueryTest {
  @Test
  void compileSearchQueriesWithPostgresDialect() throws ClassNotFoundException {
    var config = new Configuration()
        .setProperty("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
        .setProperty("hibernate.boot.allow_jdbc_metadata_access", "false")
        .setProperty("hibernate.hbm2ddl.auto", "none");
    var entities = new ClassPathScanningCandidateComponentProvider(false);
    entities.addIncludeFilter(new AnnotationTypeFilter(jakarta.persistence.Entity.class));
    for (var bean : entities.findCandidateComponents("com.outfito.backend.entity")) {
      config.addAnnotatedClass(Class.forName(bean.getBeanClassName()));
    }
    try (var factory = config.buildSessionFactory(); var session = factory.openSession()) {
      for (var repo : java.util.List.of(OrderRepository.class, ProductRepository.class)) {
        for (var method : repo.getDeclaredMethods()) {
          if (method.getName().startsWith("search") || method.getName().equals("inventoryCandidates") || method.getName().equals("department")) {
            session.createQuery(method.getAnnotation(Query.class).value(), Object.class);
          }
        }
      }
    }
  }
}
