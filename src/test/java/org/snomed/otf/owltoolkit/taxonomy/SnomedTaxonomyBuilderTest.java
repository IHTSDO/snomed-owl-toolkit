package org.snomed.otf.owltoolkit.taxonomy;

import org.ihtsdo.otf.snomedboot.ReleaseImportException;
import org.junit.Test;
import org.snomed.otf.owltoolkit.util.InputStreamSet;
import org.snomed.otf.snomedboot.testutil.ZipUtil;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.*;

public class SnomedTaxonomyBuilderTest {

	@Test
	public void testBuildTaxonomyWithInactiveDuplicateAxiom() throws IOException, ReleaseImportException {
		final SnomedTaxonomyBuilder builder = new SnomedTaxonomyBuilder();
		File intSnapshot = ZipUtil.zipDirectoryRemovingCommentsAndBlankLines("src/test/resources/duplicate-axiom-test/int-snapshot");
		File usSnapshot = ZipUtil.zipDirectoryRemovingCommentsAndBlankLines("src/test/resources/duplicate-axiom-test/us-snapshot");
		File usDelta = ZipUtil.zipDirectoryRemovingCommentsAndBlankLines("src/test/resources/duplicate-axiom-test/us-delta");
		final SnomedTaxonomy snomedTaxonomy = builder.build(new InputStreamSet(new FileInputStream(intSnapshot), new FileInputStream(usSnapshot)),
				new FileInputStream(usDelta), false);

		assertEquals("The donated axiom must remain present after the US duplicate is made inactive", 1, snomedTaxonomy.getConceptAxiomMap().get(362969004L).size());
	}

	@Test
	public void testBuildTaxonomyWithPackageTypeTagInFileNames() throws IOException, ReleaseImportException {
		String legacyNamedSnapshot = "src/test/resources/SnomedCT_MiniRF2_Base_with_Axioms_snapshot";
		final SnomedTaxonomy legacyNamed = new SnomedTaxonomyBuilder().build(
				new InputStreamSet(ZipUtil.zipDirectoryRemovingCommentsAndBlankLines(legacyNamedSnapshot)), false);

		Path taggedSnapshot = Files.createTempDirectory("tagged-snapshot");
		copyWithPackageTypeTag(Paths.get(legacyNamedSnapshot), taggedSnapshot);
		final SnomedTaxonomy tagged = new SnomedTaxonomyBuilder().build(
				new InputStreamSet(ZipUtil.zipDirectoryRemovingCommentsAndBlankLines(taggedSnapshot.toString())), false);

		assertFalse(legacyNamed.getAllConceptIds().isEmpty());
		assertFalse(legacyNamed.getConceptAxiomMap().isEmpty());
		assertEquals(legacyNamed.getAllConceptIds(), tagged.getAllConceptIds());
		assertEquals(legacyNamed.getAxiomCount(), tagged.getAxiomCount());
		assertEquals(legacyNamed.getConceptAxiomMap().keySet(), tagged.getConceptAxiomMap().keySet());
	}

	/**
	 * Copies an RF2 package, renaming its files to the current naming convention: an Edition tag after the content
	 * type, e.g. {@code sct2_DescriptionEdition_Snapshot-en_INT_20180731.txt}.
	 */
	private static void copyWithPackageTypeTag(Path source, Path target) throws IOException {
		List<Path> files;
		try (Stream<Path> paths = Files.walk(source)) {
			files = paths.filter(Files::isRegularFile).toList();
		}
		for (Path file : files) {
			String fileName = file.getFileName().toString()
					.replaceFirst("^((?:sct2|der2)_[A-Za-z]+)_", "$1Edition_");
			Path copy = target.resolve(source.relativize(file)).resolveSibling(fileName);
			Files.createDirectories(copy.getParent());
			Files.copy(file, copy);
		}
	}

}