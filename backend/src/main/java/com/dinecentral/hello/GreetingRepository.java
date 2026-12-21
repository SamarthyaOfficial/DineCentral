package com.dinecentral.hello;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * REPOSITORY: our gateway to the `greetings` table. We write only an interface.
 * Spring Data generates the implementation at startup, including the SQL.
 * JpaRepository<Greeting, Long> already gives us save(), findById(), findAll(), delete()...
 * Method names are parsed too: findFirstByOrderByIdAsc() becomes
 * "SELECT * FROM greetings ORDER BY id ASC LIMIT 1".
 */
public interface GreetingRepository extends JpaRepository<Greeting, Long> {

    Optional<Greeting> findFirstByOrderByIdAsc();
}
