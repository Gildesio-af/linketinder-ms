package zg.acelera

import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer

@SpringBootApplication
@EnableEurekaServer
class DiscoveryServiceApplication {

    static void main(String[] args) {
        SpringApplication.run(DiscoveryServiceApplication, args)
    }

}
