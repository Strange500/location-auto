package fr.ecole.location.demo;

import javax.sql.DataSource;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
class DonneesDemo implements ApplicationRunner {
    private final DataSource dataSource;

    DonneesDemo(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        var donnees = new ResourceDatabasePopulator(new ClassPathResource("demo/donnees.sql"));
        donnees.setSqlScriptEncoding("UTF-8");
        donnees.execute(dataSource);
    }
}
