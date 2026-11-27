package zg.acelera.msnucleo.repositories.candidate

import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Slice
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import zg.acelera.msnucleo.domain.Candidate

interface CandidateRepositoryJpa extends JpaRepository<Candidate, UUID> {
    Optional<Candidate> findByCpf(String cpf)

    @Query("select candidate.userId from Candidate candidate order by candidate.userId")
    Slice<UUID> findUserIds(Pageable pageable)
}
