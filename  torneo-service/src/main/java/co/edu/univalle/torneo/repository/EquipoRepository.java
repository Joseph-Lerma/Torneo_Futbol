@Query("SELECT e FROM Equipo e WHERE (SELECT COUNT(j) FROM Jugador j WHERE j.equipo = e) >= :minimo")
List<Equipo> findHabilitados(@Param("minimo") long minimo);
