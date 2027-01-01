# DeliveryCheckout

Package `com.davidparry.factory.adapter.agent`. Source: [factory-core/src/main/java/com/davidparry/factory/adapter/agent/DeliveryCheckout.java](../../../../factory-core/src/main/java/com/davidparry/factory/adapter/agent/DeliveryCheckout.java).

## The type

Files the factory may replace for delivery and the working inputs that verification must not change.

Package-private and protected members:

- `static Path root(Path sandbox, String session, String repository)`
- `static Path segment(String value)`
- `static Path relative(String value)`
- `static Path production(ProjectFacts.Checkout checkout, ProjectFacts.Target target, String value)`
- `static Path checkedFile(Path root, Path relative)`: Checks every component without following a link.
- `static void checkParents(Path root, Path file)`: Rollback may replace a linked leaf, but must never traverse a linked directory.
- `static String content(Path root, Path path)`
- `static void replace(Path root, Path path, String content)`: Renames an independent inode over the destination, leaving any hard-link peers untouched.
- `static String fingerprint(Map<String, Path> roots, ProjectFacts facts)`: Hashes working inputs, not build outputs, factory state or regular Finder metadata files.
- `static StepFailureException invalid(String detail)`

## Training

1. What is `DeliveryCheckout` responsible for?
2. Which package-private or protected methods does `DeliveryCheckout` declare?
3. What does the test `refusesAFileInPlaceOfTheSessionDirectory` cover?

### Answers

1. Files the factory may replace for delivery and the working inputs that verification must not change.
2. `root`, `segment`, `relative`, `production`, `checkedFile`, `checkParents`, `content`, `replace`, `fingerprint`, `invalid`.
3. `refusesAFileInPlaceOfTheSessionDirectory` in [factory-core/src/test/java/com/davidparry/factory/adapter/agent/DeliveryCheckoutTest.java](../../../../factory-core/src/test/java/com/davidparry/factory/adapter/agent/DeliveryCheckoutTest.java) is the first test of `DeliveryCheckout`. It exercises the behavior named by that method: refuses a file in place of the session directory. Other tests in that file: `refusesPathsWithNoValueAnEscapingParentOrAControlCharacter`, `refusesGeneratedOutputEvenIfItMatchesAnInspectedProductionRoot`, `refusesProductionPathsThatOverlapAnotherUnitsTestInputs`, `aJavaSuffixedRootIsADirectoryNotAnEditableSource`, `refusesNonNormalizedOutsideAndCheckoutRootPathsBeforeTraversingParents`, `refusesAnAbsoluteFileWhoseRealPathDiffersFromItsSpelling`, `replacesAFileOnAFileSystemWithoutPosixPermissions`, `refusesALinkToExcludedOutputInsideTheCheckout`, `refusesALinkThatWouldReadExcludedFinderMetadata`, `creatingAndUpdatingFinderMetadataDoesNotInvalidateTheSnapshot`, `finderMetadataExclusionDoesNotHideOtherInputs`, `fingerprintSeesExecutableBitChangesEvenWithoutABuildManifest`, `aLinkToAWorkingInputIsHashed`, `aLinkToAFinderMetadataDirectoryIsHashed`, `finderMetadataNeedsAFileName`, `aDirectoryNamedAsADeliveryInputIsRefused`.
