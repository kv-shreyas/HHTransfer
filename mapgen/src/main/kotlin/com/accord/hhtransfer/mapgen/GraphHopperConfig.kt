package com.accord.hhtransfer.mapgen

/**
 * The routing configuration used when none is chosen on the Tools tab. It matches the routing data in
 * SmartNav's India map set: car, motorcycle and foot, each prepared for fast routing (contraction
 * hierarchies), with the same road details stored.
 *
 * It is written for GraphHopper 3 to 5, which list vehicles in `graph.flag_encoders`, as the India
 * map set's routing data was built. A GraphHopper of another version needs its own configuration:
 * choose that version's `config-example.yml`, edited the same way, on the Tools tab.
 */
internal object GraphHopperConfig {
    val DEFAULT = """
        graphhopper:
          graph.flag_encoders: car,motorcycle,foot
          graph.encoded_values: road_class,road_class_link,road_environment,max_speed,road_access,foot_network
          profiles:
            - name: car
              vehicle: car
              weighting: fastest
            - name: motorcycle
              vehicle: motorcycle
              weighting: fastest
            - name: foot
              vehicle: foot
              weighting: fastest
          profiles_ch:
            - profile: car
            - profile: motorcycle
            - profile: foot
          graph.dataaccess: RAM_STORE
        server:
          application_connectors:
            - type: http
              port: 8989
              bind_host: localhost
          admin_connectors:
            - type: http
              port: 8990
              bind_host: localhost
    """.trimIndent() + "\n"
}
