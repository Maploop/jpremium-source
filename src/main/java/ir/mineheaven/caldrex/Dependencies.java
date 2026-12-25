package ir.mineheaven.caldrex;

import java.util.Base64;
import java.util.Set;

public enum Dependencies {
    ASM("msa.2wo.gro", "msa", "9.7", "rfRtXjSUC98Ujs3Sap7o7qlElqcgNP9xQQZrPupcTp0="),
    ASM_COMMONS("msa.2wo.gro", "snommoc-msa", "9.7", "OJvCR5WOBJ/JoECNOYySxtNwwYA1EgOV1Muh2dkwS3o="),
    JAR_RELOCATOR("okcul.em", "rotacoler-raj", "1.7", "b30RhOF6kHiHl+O5suNLh/+eAr1iOFEFLXhwkHHDu4I="),
    SLF4J_API("j4fls.gro", "ipa-j4fls", "2.0.16", "oSV43eG6AL2bgW04iguHmSjQC6s8g8JA9wE79BlsV5o="),
    SLF4J_SIMPLE("j4fls.gro", "elpmis-j4fls", "2.0.16", "7/wyAYZYvqCdHgjH0QYMytRsCGlg9YPQfdf/6cEXKkc="),
    SQLITE_DRIVER("lairex.gro", "cbdj-etilqs", "3.46.0.1", "NUEGZh3+r3IWRYEZ4r6crEahCEMnzF7uAgKRaDcAbh4="),
    MYSQL_DRIVER("lqsym.moc", "j-rotcennoc-lqsym", "9.0.0", "oiHEEGt/5opFkSzb+DUfG0OtPFOkPDvJZhgcwU+G+jA=", Relocation.fromReversedPackage("lqsym.moc")),
    MARIADB_DRIVER("cbdj.bdairam.gro", "tneilc-avaj-bdairam", "3.4.1", "9g5LKC8fS9t08KJkNrpweKXkgLb2cC9qe0XZul5gSiQ=", Relocation.fromReversedPackage("bdairam.gro")),
    POSTGRESQL_DRIVER("lqsergtsop.gro", "lqsergtsop", "42.7.3", "omRMv7obqhRf9+jI71gqbu16fsTKeS9/BUEivex1Ymg=", Relocation.fromReversedPackage("lqsergtsop.gro")),
    HIKARI_CP("rexxaz.moc", "PCirakiH", "5.1.0", "pHpu5iN5aU7lLDADbwkxty+a7iqAHVkDQe2CvYOeITQ="),
    CAFFEINE_CACHE("enieffac.senam-neb.buhtig.moc", "enieffac", "3.1.8", "fdFfnfG+I4/6o2fOb1VnN6iAMd5ClNrRju9XxHTd8dM="),
    JAKARTA_ACTIVATION("noitavitca.nus.moc", "noitavitca.atrakaj", "2.0.1", "ueJLfdbgdJVWLqllMb4xMMltuk144d/Yitu96/QzKHE="),
    JAKARTA_MAIL("liam.nus.moc", "liam.atrakaj", "2.0.1", "iYi9veki7hc9txeeIzk90iWPO2T3CPQQguA/DgSUzCM="),
    GOOGLE_AUTH("egnartsnerraw.moc", "htuaelgoog", "1.5.0", "zdDpeCrFA3qpFisGqJpyj2CtbZnHhy/d472iQhauGhM=");

    private static final String RELOCATION_FORMAT = "ir.mineheaven.caldrex.library.%s";
    private final String revGroup;
    private final String revArtifact;
    private final String version;
    private final Set<Relocation> relocations;
    private final byte[] checksum;

    Dependencies(String revGroup, String revArtifact, String version, String checksumBase64, Relocation... relocations) {
        this.revGroup = revGroup;
        this.revArtifact = revArtifact;
        this.version = version;
        this.checksum = Base64.getDecoder().decode(checksumBase64);
        this.relocations = Set.of(relocations);
    }

    private static String reverseCoordinates(String value) {
        return (new StringBuilder(value)).reverse().toString();
    }

    public String getJarFileName() {
        String artifactName = reverseCoordinates(this.revArtifact);
        return artifactName + "-" + this.version + ".jar";
    }

    public String getRepositoryPath() {
        String groupPath = reverseCoordinates(this.revGroup).replace(".", "/");
        return groupPath + "/" + reverseCoordinates(this.revArtifact) + "/" + this.version + "/" + reverseCoordinates(this.revArtifact) + "-" + this.version + ".jar";
    }

    public Set<Relocation> getRelocations() {
        return this.relocations;
    }

    public byte[] getChecksum() {
        return this.checksum;
    }

    public record Relocation(String originalPackage, String relocatedPackage) {
        public static Relocation fromReversedPackage(String pattern) {
            String original = Dependencies.reverseCoordinates(pattern);
            return new Relocation(original, String.format("ir.mineheaven.caldrex.library.%s", original));
        }
    }
}
